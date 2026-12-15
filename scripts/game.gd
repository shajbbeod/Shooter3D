extends Node2D

const WORLD_SIZE := Vector2(2200, 1400)
const PLAYER_SPEED := 245.0
const ENEMY_SPEED := 72.0
const INTERACT_DISTANCE := 125.0

var player_pos := Vector2(620, 520)
var enemy_pos := Vector2(1050, 560)
var enemy_hp := 4
var health := 100
var wood := 0
var stone := 0
var supplies := 0
var crafted_items: Dictionary = {"hacha": 0, "pico": 0, "botiquin": 0}
var shelter_stage := 0
var shelter_site := Vector2(820, 520)
var placed_parts: Array[Dictionary] = []
var build_mode := false
var selected_piece := 1
var build_rotation := 0.0
const PIECE_NAMES := ["SUELO", "PARED", "PUERTA", "VENTANA", "TECHO"]
var crates_found := 0
var move_vector := Vector2.ZERO
var joystick_id := -1
var joystick_origin := Vector2(112, 590)
var joystick_vector := Vector2.ZERO
var elapsed := 0.0
var damage_cooldown := 0.0
var defend_cooldown := 0.0
var heal_accumulator := 0.0
var game_finished := false
var message := "MISIÓN: busca suministros para preparar el refugio."
var message_time := 6.0
var trees: Array[Vector2] = []
var rocks: Array[Vector2] = []
var crates: Array[Vector2] = []
var status_label: Label
var mission_label: Label
var message_label: Label
var joystick_area: Control
var joystick_base: Panel
var joystick_knob: Panel
var gather_button: Button
var defend_button: Button
var build_button: Button
var piece_button: Button
var rotate_button: Button
var restart_button: Button
var inventory_button: Button
var crafting_button: Button
var inventory_panel: PanelContainer
var inventory_label: Label
var crafting_panel: PanelContainer
var crafting_status: Label
var craft_axe_button: Button
var craft_pickaxe_button: Button
var craft_medkit_button: Button
var use_medkit_button: Button
var inventory_slots: Dictionary = {}
var craft_cost_labels: Dictionary = {}
var hud_layer: CanvasLayer

func _ready() -> void:
	_build_world()
	var camera := Camera2D.new()
	camera.position = player_pos
	camera.zoom = Vector2(1.12, 1.12)
	camera.limit_left = 0
	camera.limit_top = 0
	camera.limit_right = int(WORLD_SIZE.x)
	camera.limit_bottom = int(WORLD_SIZE.y)
	camera.position_smoothing_enabled = true
	camera.position_smoothing_speed = 5.0
	add_child(camera)
	camera.make_current()
	_build_hud()
	get_viewport().size_changed.connect(_layout_hud)
	_layout_hud()
	queue_redraw()

func _build_world() -> void:
	for i in range(58):
		var x := 100.0 + float((i * 317) % 1980)
		var y := 100.0 + float((i * 197) % 1190)
		trees.append(Vector2(x, y))
	for i in range(26):
		var x := 130.0 + float((i * 431) % 1900)
		var y := 120.0 + float((i * 283) % 1160)
		rocks.append(Vector2(x, y))
	crates = [Vector2(790, 420), Vector2(1350, 820), Vector2(420, 930), Vector2(1710, 360), Vector2(1840, 1080)]

func _build_hud() -> void:
	hud_layer = CanvasLayer.new()
	add_child(hud_layer)

	var top_panel := PanelContainer.new()
	top_panel.name = "StatusPanel"
	top_panel.position = Vector2(18, 16)
	top_panel.custom_minimum_size = Vector2(530, 72)
	_apply_panel_style(top_panel, Color(0.055, 0.085, 0.075, 0.94), Color(0.48, 0.58, 0.43))
	hud_layer.add_child(top_panel)

	var labels := VBoxContainer.new()
	labels.add_theme_constant_override("separation", 3)
	top_panel.add_child(labels)
	status_label = Label.new()
	status_label.add_theme_font_size_override("font_size", 19)
	status_label.add_theme_color_override("font_color", Color("f2e8ce"))
	labels.add_child(status_label)
	mission_label = Label.new()
	mission_label.add_theme_font_size_override("font_size", 15)
	mission_label.add_theme_color_override("font_color", Color("c5d5b5"))
	labels.add_child(mission_label)

	message_label = Label.new()
	message_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	message_label.add_theme_font_size_override("font_size", 19)
	message_label.add_theme_color_override("font_color", Color("fff0c9"))
	message_label.add_theme_color_override("font_shadow_color", Color(0, 0, 0, 0.8))
	message_label.add_theme_constant_override("shadow_offset_x", 2)
	message_label.add_theme_constant_override("shadow_offset_y", 2)
	hud_layer.add_child(message_label)

	joystick_area = Control.new()
	joystick_area.mouse_filter = Control.MOUSE_FILTER_STOP
	joystick_area.gui_input.connect(_on_joystick_input)
	hud_layer.add_child(joystick_area)

	joystick_base = Panel.new()
	_apply_panel_style(joystick_base, Color(0.10, 0.15, 0.13, 0.72), Color(0.72, 0.78, 0.62, 0.75))
	joystick_base.mouse_filter = Control.MOUSE_FILTER_IGNORE
	hud_layer.add_child(joystick_base)
	joystick_knob = Panel.new()
	_apply_panel_style(joystick_knob, Color(0.72, 0.76, 0.61, 0.92), Color(0.94, 0.91, 0.76))
	joystick_knob.mouse_filter = Control.MOUSE_FILTER_IGNORE
	hud_layer.add_child(joystick_knob)

	gather_button = _make_button("RECOGER", Color("a77c48"))
	gather_button.pressed.connect(_gather)
	hud_layer.add_child(gather_button)
	defend_button = _make_button("DEFENDER", Color("6c7770"))
	defend_button.pressed.connect(_attack)
	hud_layer.add_child(defend_button)
	build_button = _make_button("CONSTRUIR", Color("657d59"))
	build_button.pressed.connect(_build_shelter)
	hud_layer.add_child(build_button)
	piece_button = _make_button("PIEZA: PARED", Color("78664d"))
	piece_button.pressed.connect(_cycle_piece)
	hud_layer.add_child(piece_button)
	rotate_button = _make_button("GIRAR", Color("596b75"))
	rotate_button.pressed.connect(_rotate_piece)
	hud_layer.add_child(rotate_button)
	restart_button = _make_button("REINTENTAR", Color("526b58"))
	restart_button.pressed.connect(_restart_game)
	restart_button.visible = false
	hud_layer.add_child(restart_button)

	inventory_button = _make_button("MOCHILA", Color("536b70"))
	inventory_button.custom_minimum_size = Vector2(150, 54)
	inventory_button.pressed.connect(_toggle_inventory)
	hud_layer.add_child(inventory_button)
	crafting_button = _make_button("FABRICAR", Color("806746"))
	crafting_button.custom_minimum_size = Vector2(150, 54)
	crafting_button.pressed.connect(_toggle_crafting)
	hud_layer.add_child(crafting_button)
	_build_inventory_panel()
	_build_crafting_panel()
	_update_hud()

func _apply_panel_style(panel: Control, fill: Color, border_color: Color) -> void:
	var style := StyleBoxFlat.new()
	style.bg_color = fill
	style.border_color = border_color
	style.set_border_width_all(2)
	style.set_corner_radius_all(13)
	style.content_margin_left = 13
	style.content_margin_right = 13
	style.content_margin_top = 8
	style.content_margin_bottom = 8
	panel.add_theme_stylebox_override("panel", style)

func _make_button(caption: String, fill: Color) -> Button:
	var button := Button.new()
	button.text = caption
	button.custom_minimum_size = Vector2(164, 66)
	button.add_theme_font_size_override("font_size", 18)
	button.add_theme_color_override("font_color", Color("fff5df"))
	var normal := StyleBoxFlat.new()
	normal.bg_color = fill
	normal.border_color = Color(0.86, 0.81, 0.66)
	normal.set_border_width_all(2)
	normal.set_corner_radius_all(14)
	button.add_theme_stylebox_override("normal", normal)
	var pressed := normal.duplicate()
	pressed.bg_color = fill.darkened(0.22)
	button.add_theme_stylebox_override("pressed", pressed)
	return button

func _layout_hud() -> void:
	if not is_instance_valid(joystick_area):
		return
	var size := get_viewport_rect().size
	joystick_area.position = Vector2.ZERO
	joystick_area.size = Vector2(size.x * 0.43, size.y)
	joystick_origin = Vector2(112, size.y - 112)
	joystick_base.position = joystick_origin - Vector2(58, 58)
	joystick_base.size = Vector2(116, 116)
	joystick_knob.position = joystick_origin - Vector2(24, 24)
	joystick_knob.size = Vector2(48, 48)
	gather_button.position = Vector2(size.x - 190, size.y - 166)
	defend_button.position = Vector2(size.x - 190, size.y - 88)
	build_button.position = Vector2(size.x - 190, size.y - 240)
	piece_button.position = Vector2(size.x - 190, size.y - 314)
	rotate_button.position = Vector2(size.x - 190, size.y - 388)
	restart_button.position = Vector2((size.x - 190) * 0.5, size.y * 0.58)
	inventory_button.position = Vector2(size.x - 170, 16)
	crafting_button.position = Vector2(size.x - 170, 78)
	inventory_panel.position = (size - inventory_panel.size) * 0.5
	crafting_panel.position = (size - crafting_panel.size) * 0.5
	message_label.position = Vector2(size.x * 0.30, 22)
	message_label.size = Vector2(size.x * 0.48, 42)

func _process(delta: float) -> void:
	elapsed += delta
	if game_finished:
		_update_hud()
		queue_redraw()
		return
	damage_cooldown = maxf(0.0, damage_cooldown - delta)
	defend_cooldown = maxf(0.0, defend_cooldown - delta)
	var input_dir := Input.get_vector("ui_left", "ui_right", "ui_up", "ui_down")
	if joystick_vector.length() > 0.12:
		input_dir = joystick_vector
	move_vector = input_dir.limit_length(1.0)
	var next_pos := player_pos + move_vector * PLAYER_SPEED * delta
	if next_pos.x > 40 and next_pos.x < WORLD_SIZE.x - 40 and next_pos.y > 40 and next_pos.y < WORLD_SIZE.y - 40:
		player_pos = next_pos
	var camera := get_viewport().get_camera_2d()
	if camera:
		camera.position = player_pos
	if enemy_hp > 0:
		var toward := player_pos - enemy_pos
		if toward.length() > 58:
			enemy_pos += toward.normalized() * ENEMY_SPEED * delta
		elif damage_cooldown <= 0.0:
			health = maxi(0, health - 8)
			damage_cooldown = 1.25
			message = "¡La criatura te alcanzó! Busca refugio."
			message_time = 2.0
			if health <= 0:
				game_finished = true
				message = "TE QUEDASTE SIN ENERGÍA. Inténtalo de nuevo."
				restart_button.visible = true
	# El refugio permite recuperar salud poco a poco.
	if shelter_stage >= 3 and player_pos.distance_to(shelter_site) < 125.0 and health < 100:
		heal_accumulator += delta
		if heal_accumulator >= 0.1:
			health = mini(100, health + 1)
			heal_accumulator -= 0.1
		if message_time <= 0.0:
			message = "Estás en el refugio: recuperando salud."
			message_time = 1.0
	if message_time > 0:
		message_time -= delta
	else:
		message = ""
	_update_hud()
	_update_joystick_visual()
	queue_redraw()

func _draw() -> void:
	# Suelo ilustrado: capas de hierba, tierra, senderos y claros.
	draw_rect(Rect2(Vector2.ZERO, WORLD_SIZE), Color("#536b43"))
	for i in range(180):
		var x := float((i * 193 + 71) % int(WORLD_SIZE.x))
		var y := float((i * 127 + 43) % int(WORLD_SIZE.y))
		var shade := Color("#62794b") if i % 3 == 0 else Color("#49613d")
		draw_circle(Vector2(x, y), float(14 + (i % 6) * 8), Color(shade, 0.22))
	for i in range(520):
		var p := Vector2(float((i * 149 + 230) % 2100 + 40), float((i * 211 + 90) % 1300 + 40))
		_draw_grass(p, i)
	# Senderos de tierra con bordes irregulares.
	var trail := PackedVector2Array([Vector2(-40, 1110), Vector2(170, 1050), Vector2(390, 1080), Vector2(590, 1010), Vector2(770, 900), Vector2(1010, 870), Vector2(1240, 920), Vector2(1460, 850), Vector2(1690, 760), Vector2(1950, 720), Vector2(2240, 650)])
	draw_polyline(trail, Color("#403d2c"), 112.0, true)
	draw_polyline(trail, Color("#8b7650"), 94.0, true)
	draw_polyline(trail, Color("#a99164"), 3.0, true)
	for i in range(24):
		var p := Vector2(float((i * 173 + 90) % 2100 + 40), float((i * 239 + 130) % 1300 + 40))
		draw_circle(p, float(22 + i % 4 * 8), Color("#78804b", 0.12))
	# Vegetación y elementos del mundo.
	_draw_shelter()
	for tree in trees:
		_draw_tree(tree)
	for rock in rocks:
		_draw_rock(rock)
	for crate in crates:
		_draw_crate(crate)
	for i in range(110):
		var p := Vector2(float((i * 271 + 180) % 2100 + 45), float((i * 163 + 310) % 1300 + 45))
		if p.distance_to(player_pos) > 90.0:
			_draw_bush(p, i)
	if enemy_hp > 0:
		_draw_enemy()
	_draw_survivor()
	draw_rect(Rect2(Vector2.ZERO, WORLD_SIZE), Color("#28392b"), false, 14.0)

func _draw_oval(center: Vector2, radius: Vector2, color: Color) -> void:
	draw_set_transform(center, 0.0, radius)
	draw_circle(Vector2.ZERO, 1.0, color)
	draw_set_transform(Vector2.ZERO, 0.0, Vector2.ONE)

func _draw_grass(p: Vector2, seed: int) -> void:
	var sway := sin(elapsed * 1.4 + float(seed)) * 2.0
	var base := Color("#a5ad70") if seed % 3 == 0 else Color("#899b5d")
	draw_line(p, p + Vector2(-6 + sway, -16), base, 2.5)
	draw_line(p + Vector2(1, 2), p + Vector2(7 + sway, -13), Color("#6f8b50"), 2.5)
	draw_line(p + Vector2(3, 3), p + Vector2(13 + sway, -7), Color("#c0ad70"), 2.0)
	if seed % 9 == 0:
		draw_circle(p + Vector2(12, -16), 3.5, Color("#e4ce91"))

func _draw_tree(p: Vector2) -> void:
	# Copas en capas y tronco visible, con variación de tamaño.
	var variant := int(absf(sin(p.x * 0.013 + p.y * 0.021)) * 100.0) % 4
	var scale_factor := 0.88 + float(variant) * 0.12
	var crown := 39.0 * scale_factor
	_draw_oval(p + Vector2(5, crown * 0.72), Vector2(crown, crown * 0.48), Color(0, 0, 0, 0.30))
	draw_rect(Rect2(p + Vector2(-10, 0), Vector2(20, 46) * scale_factor), Color("#503a2a"))
	draw_rect(Rect2(p + Vector2(-4, 4), Vector2(8, 37) * scale_factor), Color("#98704a"))
	draw_line(p + Vector2(0, 20), p + Vector2(-19, -9) * scale_factor, Color("#765137"), 6.0 * scale_factor)
	draw_line(p + Vector2(0, 12), p + Vector2(18, -14) * scale_factor, Color("#765137"), 6.0 * scale_factor)
	draw_circle(p + Vector2(0, -12) * scale_factor, crown, Color("#1e402b"))
	draw_circle(p + Vector2(-20, -20) * scale_factor, crown * 0.66, Color("#315b38"))
	draw_circle(p + Vector2(20, -24) * scale_factor, crown * 0.70, Color("#3e6c40"))
	draw_circle(p + Vector2(-2, 5) * scale_factor, crown * 0.68, Color("#2b5033"))
	draw_circle(p + Vector2(-17, -33) * scale_factor, crown * 0.24, Color("#789653"))
	draw_circle(p + Vector2(17, -37) * scale_factor, crown * 0.21, Color("#718d4e"))
	draw_circle(p + Vector2(3, -13) * scale_factor, crown * 0.18, Color("#587b43"))
	draw_arc(p + Vector2(-2, -10) * scale_factor, crown * 0.86, PI, TAU, 26, Color("#82975a", 0.8), 3.0 * scale_factor)
	if variant == 3:
		draw_circle(p + Vector2(0, -52) * scale_factor, 7.0, Color("#a6b66c"))

func _draw_rock(p: Vector2) -> void:
	_draw_oval(p + Vector2(5, 12), Vector2(26, 14), Color(0, 0, 0, 0.23))
	var shape := PackedVector2Array([p + Vector2(-23, 5), p + Vector2(-18, -12), p + Vector2(-4, -23), p + Vector2(13, -18), p + Vector2(24, -3), p + Vector2(19, 14), p + Vector2(1, 21), p + Vector2(-16, 15)])
	draw_colored_polygon(shape, Color("#687568"))
	draw_colored_polygon(PackedVector2Array([shape[1], shape[2], shape[3], shape[4], p + Vector2(3, -4), p + Vector2(-10, 2)]), Color("#899486"))
	draw_polyline(PackedVector2Array([shape[0], shape[1], shape[2], shape[3]]), Color("#b5b79d"), 3.0)
	draw_line(p + Vector2(-8, -7), p + Vector2(5, -14), Color("#d0c8a8"), 2.0)

func _draw_crate(p: Vector2) -> void:
	draw_rect(Rect2(p + Vector2(-23, -15), Vector2(46, 36)), Color("5a3c28"))
	draw_rect(Rect2(p + Vector2(-20, -18), Vector2(40, 34)), Color("a87542"))
	draw_rect(Rect2(p + Vector2(-20, -18), Vector2(40, 34)), Color("d2a66a"), false, 3.0)
	draw_line(p + Vector2(-16, -15), p + Vector2(16, 13), Color("68462e"), 4.0)
	draw_line(p + Vector2(16, -15), p + Vector2(-16, 13), Color("68462e"), 4.0)
	draw_circle(p, 4.0, Color("e1c28a"))

func _draw_bush(p: Vector2, seed: int) -> void:
	_draw_oval(p + Vector2(3, 8), Vector2(23, 10), Color(0, 0, 0, 0.16))
	draw_circle(p, 18, Color("294b30"))
	draw_circle(p + Vector2(-10, -4), 12, Color("3c6338"))
	draw_circle(p + Vector2(9, -6), 13, Color("456e3e"))
	if seed % 4 == 0:
		draw_circle(p + Vector2(4, -12), 3, Color("b2a45f"))

func _draw_enemy() -> void:
	var pulse := sin(elapsed * 4.0) * 2.0
	_draw_oval(enemy_pos + Vector2(0, 13), Vector2(30, 16), Color(0, 0, 0, 0.28))
	draw_circle(enemy_pos, 25.0 + pulse, Color("70423b"))
	draw_circle(enemy_pos + Vector2(-10, -7), 11, Color("94594b"))
	draw_circle(enemy_pos + Vector2(10, -7), 11, Color("94594b"))
	draw_circle(enemy_pos + Vector2(-8, -4), 4, Color("f0d5a0"))
	draw_circle(enemy_pos + Vector2(8, -4), 4, Color("f0d5a0"))
	draw_rect(Rect2(enemy_pos + Vector2(-25, -42), Vector2(50, 6)), Color("342c29"))
	draw_rect(Rect2(enemy_pos + Vector2(-25, -42), Vector2(50.0 * float(enemy_hp) / 4.0, 6)), Color("d67b64"))

func _draw_survivor() -> void:
	# Sprite humano de mayor tamaño: silueta, ropa, mochila y animación al andar.
	var walking := move_vector.length() > 0.1
	var bob := sin(elapsed * 12.0) * 3.5 if walking else 0.0
	var step := sin(elapsed * 12.0) * 6.0 if walking else 0.0
	_draw_oval(player_pos + Vector2(1, 25), Vector2(31, 17), Color(0, 0, 0, 0.34))
	# Mochila y correas.
	draw_rect(Rect2(player_pos + Vector2(13, -14 + bob), Vector2(17, 29)), Color("#59402e"))
	draw_rect(Rect2(player_pos + Vector2(15, -11 + bob), Vector2(13, 22)), Color("#987044"))
	draw_rect(Rect2(player_pos + Vector2(16, -7 + bob), Vector2(11, 8)), Color("#b18a52"))
	# Piernas y botas.
	draw_line(player_pos + Vector2(-8, 12 + bob), player_pos + Vector2(-11 - step, 25 + bob), Color("#354039"), 9.0)
	draw_line(player_pos + Vector2(7, 12 + bob), player_pos + Vector2(10 + step, 25 + bob), Color("#354039"), 9.0)
	_draw_oval(player_pos + Vector2(-12 - step, 26 + bob), Vector2(9, 5), Color("#252d28"))
	_draw_oval(player_pos + Vector2(11 + step, 26 + bob), Vector2(9, 5), Color("#252d28"))
	# Brazos y chaqueta con sombreado.
	draw_line(player_pos + Vector2(-13, -6 + bob), player_pos + Vector2(-20, 10 + bob), Color("#b98159"), 9.0)
	draw_line(player_pos + Vector2(12, -6 + bob), player_pos + Vector2(19, 10 + bob), Color("#b98159"), 9.0)
	draw_rect(Rect2(player_pos + Vector2(-14, -16 + bob), Vector2(28, 31)), Color("#294f5b"))
	draw_rect(Rect2(player_pos + Vector2(-10, -14 + bob), Vector2(20, 25)), Color("#477b80"))
	draw_line(player_pos + Vector2(0, -12 + bob), player_pos + Vector2(0, 12 + bob), Color("#d5bd91"), 2.5)
	draw_rect(Rect2(player_pos + Vector2(-3, -3 + bob), Vector2(6, 7)), Color("#c19b68"))
	# Cuello, cabeza, pelo y rostro.
	draw_rect(Rect2(player_pos + Vector2(-5, -22 + bob), Vector2(10, 10)), Color("#b77f59"))
	draw_circle(player_pos + Vector2(0, -31 + bob), 13, Color("#c58e68"))
	draw_arc(player_pos + Vector2(0, -32 + bob), 13, PI, TAU, 20, Color("#302821"), 7.0)
	draw_circle(player_pos + Vector2(-5, -32 + bob), 2.0, Color("#292722"))
	draw_circle(player_pos + Vector2(5, -32 + bob), 2.0, Color("#292722"))
	draw_line(player_pos + Vector2(-5, -39 + bob), player_pos + Vector2(5, -39 + bob), Color("#292722"), 3.0)

func _on_joystick_input(event: InputEvent) -> void:
	if event is InputEventScreenTouch:
		if event.pressed and event.position.x < joystick_area.size.x:
			joystick_id = event.index
			_update_joystick(event.position)
		elif not event.pressed and event.index == joystick_id:
			joystick_id = -1
			joystick_vector = Vector2.ZERO
	elif event is InputEventScreenDrag and event.index == joystick_id:
		_update_joystick(event.position)
	elif event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
		if event.pressed and event.position.x < joystick_area.size.x:
			joystick_id = 0
			_update_joystick(event.position)
		else:
			joystick_id = -1
			joystick_vector = Vector2.ZERO
	elif event is InputEventMouseMotion and joystick_id == 0 and Input.is_mouse_button_pressed(MOUSE_BUTTON_LEFT):
		_update_joystick(event.position)

func _update_joystick(pos: Vector2) -> void:
	joystick_vector = ((pos - joystick_origin) / 76.0).limit_length(1.0)

func _update_joystick_visual() -> void:
	if is_instance_valid(joystick_knob):
		joystick_knob.position = joystick_origin + joystick_vector * 38.0 - Vector2(24, 24)

func _attack() -> void:
	if enemy_hp <= 0:
		message = "La zona está despejada. Sigue explorando."
	elif player_pos.distance_to(enemy_pos) < INTERACT_DISTANCE and defend_cooldown <= 0.0:
		enemy_hp -= 1
		defend_cooldown = 0.7
		message = "¡Te defendiste! La amenaza retrocede."
		if enemy_hp <= 0:
			message = "Zona segura por ahora. Continúa buscando cajas."
	elif player_pos.distance_to(enemy_pos) < INTERACT_DISTANCE:
		message = "Espera un momento antes de volver a defenderte."
	else:
		message = "La amenaza está lejos. Acércate con cuidado."
	message_time = 2.5

func _restart_game() -> void:
	get_tree().reload_current_scene()

func _nearest_index(points: Array[Vector2]) -> int:
	var closest := -1
	var best_distance := 1000000.0
	for i in range(points.size()):
		var distance := player_pos.distance_to(points[i])
		if distance < best_distance:
			best_distance = distance
			closest = i
	return closest

func _gather() -> void:
	var crate_index := _nearest_index(crates)
	var tree_index := _nearest_index(trees)
	var rock_index := _nearest_index(rocks)
	var crate_distance := player_pos.distance_to(crates[crate_index]) if crate_index >= 0 else 1000000.0
	var tree_distance := player_pos.distance_to(trees[tree_index]) if tree_index >= 0 else 1000000.0
	var rock_distance := player_pos.distance_to(rocks[rock_index]) if rock_index >= 0 else 1000000.0
	var nearest_distance := minf(crate_distance, minf(tree_distance, rock_distance))
	if nearest_distance > INTERACT_DISTANCE:
		message = "Acércate a un árbol, roca o caja para recoger materiales."
	elif nearest_distance == crate_distance:
		crates.remove_at(crate_index)
		wood += 3
		supplies += 1
		crates_found += 1
		message = "Caja abierta: +3 madera y +1 suministro."
	elif nearest_distance == tree_distance:
		trees.remove_at(tree_index)
		var wood_gained := 2 + (1 if crafted_items["hacha"] > 0 else 0)
		wood += wood_gained
		message = "Recogiste +%d madera del árbol." % wood_gained
	else:
		rocks.remove_at(rock_index)
		var stone_gained := 2 + (1 if crafted_items["pico"] > 0 else 0)
		stone += stone_gained
		message = "Recogiste +%d piedra de la roca." % stone_gained
	message_time = 3.0
	_update_hud()
	_refresh_inventory_panel()
	queue_redraw()

func _build_shelter() -> void:
	if shelter_stage < 3:
		if player_pos.distance_to(shelter_site) > 175.0:
			message = "Acércate al solar marcado para construir tu refugio."
		elif shelter_stage == 0 and wood >= 6 and stone >= 4:
			wood -= 6
			stone -= 4
			shelter_stage = 1
			message = "¡Cimientos construidos! Ahora levanta las paredes."
		elif shelter_stage == 0:
			message = "Necesitas 6 madera y 4 piedra para los cimientos."
		elif shelter_stage == 1 and wood >= 10 and stone >= 2:
			wood -= 10
			stone -= 2
			shelter_stage = 2
			message = "¡Paredes levantadas! Falta construir el techo."
		elif shelter_stage == 1:
			message = "Necesitas 10 madera y 2 piedra para las paredes."
		elif shelter_stage == 2 and wood >= 8:
			wood -= 8
			shelter_stage = 3
			message = "¡REFUGIO TERMINADO! Activa construcción libre para ampliarlo."
		elif shelter_stage == 2:
			message = "Necesitas 8 madera para terminar el techo."
	else:
		build_mode = not build_mode
		message = "Modo construcción: toca un lugar cercano para colocar " + PIECE_NAMES[selected_piece].to_lower() + "." if build_mode else "Modo construcción desactivado."
	build_button.text = "CANCELAR" if build_mode else "CONSTRUIR"
	message_time = 3.0
	_update_hud()
	queue_redraw()

func _cycle_piece() -> void:
	selected_piece = (selected_piece + 1) % PIECE_NAMES.size()
	piece_button.text = "PIEZA: " + PIECE_NAMES[selected_piece]
	message = "Pieza seleccionada: " + PIECE_NAMES[selected_piece].to_lower()
	message_time = 2.0

func _rotate_piece() -> void:
	build_rotation += PI / 2.0
	if build_rotation >= TAU:
		build_rotation = 0.0
	message = "Orientación de pieza cambiada."
	message_time = 1.5

func _input(event: InputEvent) -> void:
	if not build_mode or shelter_stage < 3 or game_finished:
		return
	var screen_pos := Vector2.ZERO
	var pressed := false
	if event is InputEventScreenTouch:
		screen_pos = event.position
		pressed = event.pressed
	elif event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
		screen_pos = event.position
		pressed = event.pressed
	if not pressed:
		return
	var viewport_size := get_viewport_rect().size
	# Reservar los bordes para joystick y botones del HUD.
	if screen_pos.x < viewport_size.x * 0.43 or screen_pos.x > viewport_size.x - 205.0:
		return
	if screen_pos.y < 80.0 or screen_pos.y > viewport_size.y - 12.0:
		return
	var world_pos: Vector2 = get_canvas_transform().affine_inverse() * screen_pos
	world_pos = Vector2(round(world_pos.x / 48.0) * 48.0, round(world_pos.y / 48.0) * 48.0)
	if world_pos.distance_to(player_pos) > 300.0 or world_pos.distance_to(shelter_site) > 560.0:
		message = "Construye cerca de tu personaje y del refugio."
		message_time = 2.0
		return
	var cost_wood: int = [4, 3, 5, 3, 6][selected_piece]
	var cost_stone: int = [0, 1, 0, 2, 0][selected_piece]
	if wood < cost_wood or stone < cost_stone:
		message = "Faltan materiales: " + str(cost_wood) + " madera y " + str(cost_stone) + " piedra."
		message_time = 2.5
		return
	for part in placed_parts:
		if Vector2(part["position"]).distance_to(world_pos) < 30.0:
			message = "Ese espacio ya está ocupado."
			message_time = 2.0
			return
	wood -= cost_wood
	stone -= cost_stone
	placed_parts.append({"kind": selected_piece, "position": world_pos, "rotation": build_rotation})
	message = PIECE_NAMES[selected_piece].capitalize() + " colocada. Puedes seguir construyendo."
	message_time = 2.0
	_update_hud()
	queue_redraw()

func _draw_shelter() -> void:
	var plot := Rect2(shelter_site - Vector2(105, 78), Vector2(210, 156))
	draw_rect(plot, Color("#4a5144"), false, 4)
	if shelter_stage == 0:
		draw_rect(plot, Color(0.65, 0.58, 0.39, 0.16))
		draw_string(ThemeDB.fallback_font, shelter_site + Vector2(-66, 5), "SOLAR VACÍO", HORIZONTAL_ALIGNMENT_LEFT, -1, 16, Color("#e6d6ac"))
		return
	# Piso de madera con tablones y borde.
	draw_rect(Rect2(shelter_site - Vector2(92, 64), Vector2(184, 128)), Color("#897653"))
	for plank in range(5):
		var y := -52.0 + float(plank) * 25.0
		draw_line(shelter_site + Vector2(-86, y), shelter_site + Vector2(86, y), Color("#a98c61", 0.65), 2.0)
	draw_rect(Rect2(shelter_site - Vector2(92, 64), Vector2(184, 128)), Color("#c4a878"), false, 5)
	if shelter_stage >= 2:
		draw_rect(Rect2(shelter_site - Vector2(92, 64), Vector2(184, 15)), Color("#604b35"))
		draw_rect(Rect2(shelter_site - Vector2(92, -49), Vector2(15, 98)), Color("#604b35"))
		draw_rect(Rect2(shelter_site + Vector2(77, -49), Vector2(15, 98)), Color("#604b35"))
		draw_rect(Rect2(shelter_site + Vector2(-20, 20), Vector2(40, 44)), Color("#342d26"))
		# Ventanas con marcos y reflejos.
		for wx in [-70.0, 34.0]:
			draw_rect(Rect2(shelter_site + Vector2(wx, -38), Vector2(38, 32)), Color("#8eb1a3"))
			draw_rect(Rect2(shelter_site + Vector2(wx, -38), Vector2(38, 32)), Color("#d2bd8b"), false, 4.0)
			draw_line(shelter_site + Vector2(wx + 19, -37), shelter_site + Vector2(wx + 19, -7), Color("#76563c"), 3.0)
			draw_line(shelter_site + Vector2(wx + 1, -22), shelter_site + Vector2(wx + 37, -22), Color("#76563c"), 3.0)
	if shelter_stage >= 3:
		var roof := PackedVector2Array([shelter_site + Vector2(-118, -58), shelter_site + Vector2(0, -128), shelter_site + Vector2(118, -58)])
		draw_colored_polygon(roof, Color("#68472f"))
		draw_colored_polygon(PackedVector2Array([roof[0], roof[1], shelter_site + Vector2(0, -103), shelter_site + Vector2(-100, -52)]), Color("#805b3d"))
		draw_polyline(PackedVector2Array([roof[0], roof[1], roof[2]]), Color("#c49b67"), 8.0)
		draw_line(shelter_site + Vector2(-96, -57), shelter_site + Vector2(96, -57), Color("#a77b50"), 5.0)
	_draw_placed_parts()

func _draw_placed_parts() -> void:
	for part in placed_parts:
		var p: Vector2 = part["position"]
		var kind: int = part["kind"]
		var rotation: float = part["rotation"]
		draw_set_transform(p, rotation, Vector2.ONE)
		match kind:
			0:
				draw_rect(Rect2(-24, -24, 48, 48), Color("9b8964"))
				draw_rect(Rect2(-24, -24, 48, 48), Color("d1b98b"), false, 3)
			1:
				draw_rect(Rect2(-24, -7, 48, 14), Color("76543a"))
				draw_rect(Rect2(-24, -7, 48, 14), Color("c49b67"), false, 2)
			2:
				draw_rect(Rect2(-24, -8, 48, 16), Color("4b382a"))
				draw_rect(Rect2(-20, -5, 40, 10), Color("a77c48"))
				draw_circle(Vector2(13, 0), 2.5, Color("f0d58e"))
			3:
				draw_rect(Rect2(-24, -8, 48, 16), Color("76543a"))
				draw_rect(Rect2(-15, -5, 30, 10), Color("9bb9b4"))
				draw_rect(Rect2(-15, -5, 30, 10), Color("e2d9b8"), false, 2)
			4:
				draw_colored_polygon(PackedVector2Array([Vector2(-28, 12), Vector2(0, -16), Vector2(28, 12)]), Color("76563c"))
				draw_polyline(PackedVector2Array([Vector2(-28, 12), Vector2(0, -16), Vector2(28, 12)]), Color("c49b67"), 4.0)
		draw_set_transform(Vector2.ZERO, 0.0, Vector2.ONE)

func _update_hud() -> void:
	if is_instance_valid(status_label):
		status_label.text = "SALUD %d   |   MADERA %d   |   PIEDRA %d   |   SUMINISTROS %d" % [health, wood, stone, supplies]
	_refresh_inventory_panel()
	if is_instance_valid(mission_label):
		mission_label.text = "REFUGIO: %s   •   cajas %d/3   •   piezas %d" % [["solar vacío", "cimientos", "paredes", "terminado"][shelter_stage], mini(crates_found, 3), placed_parts.size()]
	if is_instance_valid(message_label):
		message_label.text = message


func _make_section_title(caption: String) -> Label:
	var label := Label.new()
	label.text = caption
	label.add_theme_font_size_override("font_size", 17)
	label.add_theme_color_override("font_color", Color("c9b78d"))
	return label

func _make_inventory_slot(key: String, caption: String) -> PanelContainer:
	var slot := PanelContainer.new()
	slot.custom_minimum_size = Vector2(155, 86)
	_apply_panel_style(slot, Color(0.13, 0.17, 0.14, 0.98), Color("6f8067"))
	var stack := VBoxContainer.new()
	stack.add_theme_constant_override("separation", 3)
	slot.add_child(stack)
	var name_label := Label.new()
	name_label.text = caption
	name_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	name_label.add_theme_font_size_override("font_size", 15)
	name_label.add_theme_color_override("font_color", Color("e2d8bf"))
	stack.add_child(name_label)
	var count_label := Label.new()
	count_label.text = "0"
	count_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	count_label.add_theme_font_size_override("font_size", 25)
	count_label.add_theme_color_override("font_color", Color("fff0c9"))
	stack.add_child(count_label)
	inventory_slots[key] = count_label
	return slot

func _build_inventory_panel() -> void:
	inventory_panel = PanelContainer.new()
	inventory_panel.custom_minimum_size = Vector2(550, 430)
	inventory_panel.visible = false
	_apply_panel_style(inventory_panel, Color(0.055, 0.085, 0.075, 0.98), Color("b2a17b"))
	hud_layer.add_child(inventory_panel)
	var box := VBoxContainer.new()
	box.add_theme_constant_override("separation", 9)
	inventory_panel.add_child(box)
	var title := Label.new()
	title.text = "MOCHILA"
	title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	title.add_theme_font_size_override("font_size", 25)
	title.add_theme_color_override("font_color", Color("f2e8ce"))
	box.add_child(title)
	box.add_child(_make_section_title("RECURSOS"))
	var resources := GridContainer.new()
	resources.columns = 3
	resources.add_theme_constant_override("h_separation", 8)
	resources.add_theme_constant_override("v_separation", 8)
	box.add_child(resources)
	resources.add_child(_make_inventory_slot("madera", "MADERA"))
	resources.add_child(_make_inventory_slot("piedra", "PIEDRA"))
	resources.add_child(_make_inventory_slot("suministros", "SUMINISTROS"))
	box.add_child(_make_section_title("HERRAMIENTAS Y SALUD"))
	var items := GridContainer.new()
	items.columns = 3
	items.add_theme_constant_override("h_separation", 8)
	box.add_child(items)
	items.add_child(_make_inventory_slot("hacha", "HACHAS"))
	items.add_child(_make_inventory_slot("pico", "PICOS"))
	items.add_child(_make_inventory_slot("botiquin", "BOTIQUINES"))
	use_medkit_button = _make_button("USAR BOTIQUÍN", Color("687b55"))
	use_medkit_button.custom_minimum_size = Vector2(0, 52)
	use_medkit_button.pressed.connect(_use_medkit)
	box.add_child(use_medkit_button)
	var close_button := _make_button("CERRAR", Color("596b75"))
	close_button.custom_minimum_size = Vector2(0, 48)
	close_button.pressed.connect(func(): inventory_panel.visible = false)
	box.add_child(close_button)
	_refresh_inventory_panel()

func _make_recipe_row(item: String, caption: String, cost: String, fill: Color) -> HBoxContainer:
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 12)
	var details := VBoxContainer.new()
	details.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	var recipe_name := Label.new()
	recipe_name.text = caption
	recipe_name.add_theme_font_size_override("font_size", 18)
	recipe_name.add_theme_color_override("font_color", Color("f2e8ce"))
	details.add_child(recipe_name)
	var cost_label := Label.new()
	cost_label.text = cost
	cost_label.add_theme_font_size_override("font_size", 14)
	cost_label.add_theme_color_override("font_color", Color("c9b78d"))
	details.add_child(cost_label)
	craft_cost_labels[item] = cost_label
	row.add_child(details)
	var button := _make_button("FABRICAR", fill)
	button.custom_minimum_size = Vector2(175, 62)
	button.pressed.connect(func(): _craft_item(item))
	match item:
		"hacha": craft_axe_button = button
		"pico": craft_pickaxe_button = button
		"botiquin": craft_medkit_button = button
	row.add_child(button)
	return row

func _build_crafting_panel() -> void:
	crafting_panel = PanelContainer.new()
	crafting_panel.custom_minimum_size = Vector2(590, 420)
	crafting_panel.visible = false
	_apply_panel_style(crafting_panel, Color(0.055, 0.085, 0.075, 0.98), Color("b2a17b"))
	hud_layer.add_child(crafting_panel)
	var box := VBoxContainer.new()
	box.add_theme_constant_override("separation", 12)
	crafting_panel.add_child(box)
	var title := Label.new()
	title.text = "MESA DE FABRICACIÓN"
	title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	title.add_theme_font_size_override("font_size", 25)
	title.add_theme_color_override("font_color", Color("f2e8ce"))
	box.add_child(title)
	crafting_status = Label.new()
	crafting_status.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	crafting_status.add_theme_color_override("font_color", Color("d8c9a5"))
	box.add_child(crafting_status)
	box.add_child(_make_recipe_row("hacha", "HACHA", "5 madera + 2 piedra", Color("806746")))
	box.add_child(_make_recipe_row("pico", "PICO", "4 madera + 3 piedra", Color("806746")))
	box.add_child(_make_recipe_row("botiquin", "BOTIQUÍN", "1 madera + 2 suministros", Color("687b55")))
	var close_button := _make_button("CERRAR", Color("596b75"))
	close_button.custom_minimum_size = Vector2(0, 48)
	close_button.pressed.connect(func(): crafting_panel.visible = false)
	box.add_child(close_button)
	_refresh_inventory_panel()

func _toggle_inventory() -> void:
	inventory_panel.visible = not inventory_panel.visible
	if inventory_panel.visible:
		crafting_panel.visible = false
	_refresh_inventory_panel()

func _toggle_crafting() -> void:
	crafting_panel.visible = not crafting_panel.visible
	if crafting_panel.visible:
		inventory_panel.visible = false
	_refresh_inventory_panel()

func _refresh_inventory_panel() -> void:
	if inventory_slots.size() > 0:
		inventory_slots["madera"].text = str(wood)
		inventory_slots["piedra"].text = str(stone)
		inventory_slots["suministros"].text = str(supplies)
		inventory_slots["hacha"].text = str(crafted_items["hacha"])
		inventory_slots["pico"].text = str(crafted_items["pico"])
		inventory_slots["botiquin"].text = str(crafted_items["botiquin"])
	if is_instance_valid(use_medkit_button):
		use_medkit_button.disabled = crafted_items["botiquin"] <= 0 or health >= 100
	if is_instance_valid(crafting_status):
		crafting_status.text = "Materiales: %d madera  •  %d piedra  •  %d suministros" % [wood, stone, supplies]
	if is_instance_valid(craft_axe_button):
		craft_axe_button.disabled = wood < 5 or stone < 2
		craft_pickaxe_button.disabled = wood < 4 or stone < 3
		craft_medkit_button.disabled = wood < 1 or supplies < 2

func _craft_item(item: String) -> void:
	var cost_wood := 0
	var cost_stone := 0
	var cost_supplies := 0
	match item:
		"hacha":
			cost_wood = 5
			cost_stone = 2
		"pico":
			cost_wood = 4
			cost_stone = 3
		"botiquin":
			cost_wood = 1
			cost_supplies = 2
	if wood < cost_wood or stone < cost_stone or supplies < cost_supplies:
		crafting_status.text = "No tienes materiales suficientes para fabricar eso."
		return
	wood -= cost_wood
	stone -= cost_stone
	supplies -= cost_supplies
	crafted_items[item] += 1
	crafting_status.text = "¡Fabricaste: %s!" % item.capitalize()
	message = "Objeto fabricado: %s." % item.capitalize()
	message_time = 2.5
	_update_hud()
	_refresh_inventory_panel()

func _use_medkit() -> void:
	if crafted_items["botiquin"] <= 0:
		return
	if health >= 100:
		message = "Tu salud ya está completa."
		message_time = 2.0
		return
	crafted_items["botiquin"] -= 1
	health = mini(100, health + 35)
	message = "Usaste un botiquín y recuperaste salud."
	message_time = 2.5
	_update_hud()
	_refresh_inventory_panel()
