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
var supplies := 0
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
var restart_button: Button
var hud_layer: CanvasLayer

func _ready() -> void:
	_build_world()
	var camera := Camera2D.new()
	camera.position = player_pos
	camera.zoom = Vector2(1.0, 1.0)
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
	for i in range(34):
		var x := 100.0 + float((i * 317) % 1980)
		var y := 100.0 + float((i * 197) % 1190)
		trees.append(Vector2(x, y))
	for i in range(18):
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
	top_panel.custom_minimum_size = Vector2(410, 72)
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
	restart_button = _make_button("REINTENTAR", Color("526b58"))
	restart_button.pressed.connect(_restart_game)
	restart_button.visible = false
	hud_layer.add_child(restart_button)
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
	restart_button.position = Vector2((size.x - 190) * 0.5, size.y * 0.58)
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
	if player_pos.distance_to(Vector2(820, 520)) < 105.0 and health < 100:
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
	draw_rect(Rect2(Vector2.ZERO, WORLD_SIZE), Color("263b32"))
	# Senderos y claros del bosque
	for i in range(7):
		var p := Vector2(90 + i * 330, 210 + (i % 3) * 310)
		draw_circle(p, 112, Color(0.30, 0.39, 0.29, 0.22))
	draw_polyline(PackedVector2Array([Vector2(0, 1120), Vector2(420, 990), Vector2(790, 1030), Vector2(1120, 820), Vector2(1520, 860), Vector2(2200, 620)]), Color("887c5d"), 34.0)
	draw_polyline(PackedVector2Array([Vector2(0, 1120), Vector2(420, 990), Vector2(790, 1030), Vector2(1120, 820), Vector2(1520, 860), Vector2(2200, 620)]), Color("a99a70"), 3.0)

	# Refugio central y zona de campamento
	draw_rect(Rect2(Vector2(500, 280), Vector2(600, 470)), Color("465047"), false, 9)
	draw_rect(Rect2(Vector2(550, 325), Vector2(500, 370)), Color("596052"))
	draw_rect(Rect2(Vector2(735, 365), Vector2(180, 130)), Color("806b4e"))
	draw_rect(Rect2(Vector2(720, 350), Vector2(210, 30)), Color("403a32"))
	draw_rect(Rect2(Vector2(805, 485), Vector2(42, 78)), Color("302b26"))
	draw_rect(Rect2(Vector2(585, 555), Vector2(110, 75)), Color("756b55"))
	draw_rect(Rect2(Vector2(585, 555), Vector2(110, 75)), Color("c1a77a"), false, 4)
	# Ventanas y señales
	draw_rect(Rect2(Vector2(600, 380), Vector2(48, 55)), Color("9aa18a"))
	draw_rect(Rect2(Vector2(960, 380), Vector2(48, 55)), Color("9aa18a"))
	draw_line(Vector2(624, 380), Vector2(624, 435), Color("4a5147"), 3)
	draw_line(Vector2(984, 380), Vector2(984, 435), Color("4a5147"), 3)

	for tree in trees:
		draw_circle(tree + Vector2(5, 11), 34, Color(0, 0, 0, 0.22))
		draw_circle(tree, 32, Color("172820"))
		draw_circle(tree + Vector2(-8, -9), 23, Color("31513a"))
		draw_circle(tree + Vector2(8, 5), 12, Color("426744"))
	for rock in rocks:
		draw_circle(rock + Vector2(4, 6), 15, Color(0, 0, 0, 0.18))
		draw_circle(rock, 14, Color("626b5e"))
		draw_circle(rock + Vector2(-4, -4), 6, Color("899080"))
	for crate in crates:
		draw_rect(Rect2(crate - Vector2(22, 18), Vector2(44, 36)), Color("a87945"))
		draw_rect(Rect2(crate - Vector2(22, 18), Vector2(44, 36)), Color("e0b979"), false, 3)
		draw_line(crate + Vector2(-18, -14), crate + Vector2(18, 14), Color("5a3d2c"), 4)
		draw_line(crate + Vector2(18, -14), crate + Vector2(-18, 14), Color("5a3d2c"), 4)

	# Criatura ficticia con animación de pulso
	if enemy_hp > 0:
		var pulse := sin(elapsed * 4.0) * 2.0
		draw_circle(enemy_pos + Vector2(0, 9), 28, Color(0, 0, 0, 0.25))
		draw_circle(enemy_pos, 24 + pulse, Color("8d5149"))
		draw_circle(enemy_pos + Vector2(-8, -5), 5, Color("e9c9a0"))
		draw_circle(enemy_pos + Vector2(8, -5), 5, Color("e9c9a0"))
		draw_rect(Rect2(enemy_pos + Vector2(-24, -39), Vector2(48, 5)), Color("342c29"))
		draw_rect(Rect2(enemy_pos + Vector2(-24, -39), Vector2(48.0 * float(enemy_hp) / 4.0, 5)), Color("d67b64"))

	# Personaje con animación sencilla al caminar
	var bob := sin(elapsed * 11.0) * 2.5 if move_vector.length() > 0.1 else 0.0
	draw_circle(player_pos + Vector2(0, 11), 22, Color(0, 0, 0, 0.25))
	draw_circle(player_pos + Vector2(0, bob), 20, Color("d5bd8a"))
	draw_circle(player_pos + Vector2(0, -5 + bob), 13, Color("405c68"))
	draw_circle(player_pos + Vector2(-4, -8 + bob), 3, Color("e9dfc7"))
	draw_rect(Rect2(Vector2.ZERO, WORLD_SIZE), Color("111a16"), false, 12)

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

func _gather() -> void:
	var closest_index := -1
	var best := 100000.0
	for i in range(crates.size()):
		var d := player_pos.distance_to(crates[i])
		if d < best:
			best = d
			closest_index = i
	if best < INTERACT_DISTANCE and closest_index >= 0:
		crates.remove_at(closest_index)
		wood += 3
		supplies += 1
		crates_found += 1
		message = "Recursos encontrados: +3 madera y +1 suministro."
		if crates_found >= 3:
			message = "¡MISIÓN CUMPLIDA! Encontraste los suministros necesarios."
			game_finished = true
			restart_button.visible = true
	else:
		message = "No hay cajas cerca. Busca los iconos de cajas en el bosque."
	message_time = 3.0

func _update_hud() -> void:
	if is_instance_valid(status_label):
		status_label.text = "SALUD %d   |   MADERA %d   |   SUMINISTROS %d" % [health, wood, supplies]
	if is_instance_valid(mission_label):
		mission_label.text = "OBJETIVO: cajas %d/3   •   explora el bosque" % mini(crates_found, 3)
	if is_instance_valid(message_label):
		message_label.text = message
