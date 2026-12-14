extends Node2D

const WORLD_SIZE := Vector2(2200, 1400)
const PLAYER_SPEED := 245.0
const ENEMY_SPEED := 92.0

var player_pos := Vector2(620, 520)
var enemy_pos := Vector2(1050, 560)
var enemy_hp := 3
var health := 100
var wood := 0
var supplies := 0
var move_vector := Vector2.ZERO
var joystick_id := -1
var joystick_origin := Vector2(115, 590)
var joystick_vector := Vector2.ZERO
var message := "Explora el refugio abandonado."
var message_time := 4.0
var trees: Array[Vector2] = []
var crates: Array[Vector2] = []
var status_label: Label
var message_label: Label
var joystick: Control

func _ready() -> void:
	_build_world()
	var camera := Camera2D.new()
	camera.position = player_pos
	camera.enabled = true
	add_child(camera)
	camera.make_current()
	_build_hud()
	queue_redraw()

func _build_world() -> void:
	for i in range(24):
		var x := 170.0 + float((i * 317) % 1850)
		var y := 150.0 + float((i * 197) % 1080)
		trees.append(Vector2(x, y))
	crates = [Vector2(790, 420), Vector2(1350, 820), Vector2(420, 930)]

func _build_hud() -> void:
	var hud := CanvasLayer.new()
	add_child(hud)
	var panel := PanelContainer.new()
	panel.position = Vector2(18, 16)
	panel.custom_minimum_size = Vector2(360, 76)
	hud.add_child(panel)
	status_label = Label.new()
	status_label.add_theme_font_size_override("font_size", 22)
	panel.add_child(status_label)
	message_label = Label.new()
	message_label.position = Vector2(400, 24)
	message_label.add_theme_font_size_override("font_size", 22)
	message_label.add_theme_color_override("font_color", Color(0.93, 0.91, 0.78))
	hud.add_child(message_label)
	joystick = Control.new()
	joystick.position = Vector2.ZERO
	joystick.size = Vector2(280, 720)
	joystick.mouse_filter = Control.MOUSE_FILTER_STOP
	joystick.gui_input.connect(_on_joystick_input)
	hud.add_child(joystick)
	var gather_button := Button.new()
	gather_button.text = "RECOGER"
	gather_button.position = Vector2(1080, 490)
	gather_button.size = Vector2(170, 70)
	gather_button.add_theme_font_size_override("font_size", 20)
	gather_button.pressed.connect(_gather)
	hud.add_child(gather_button)
	var attack_button := Button.new()
	attack_button.text = "DEFENDER"
	attack_button.position = Vector2(1080, 590)
	attack_button.size = Vector2(170, 76)
	attack_button.add_theme_font_size_override("font_size", 21)
	attack_button.pressed.connect(_attack)
	hud.add_child(attack_button)
	_update_hud()

func _process(delta: float) -> void:
	var input_dir := Input.get_vector("ui_left", "ui_right", "ui_up", "ui_down")
	if joystick_vector.length() > 0.12:
		input_dir = joystick_vector
	move_vector = input_dir.normalized()
	var next_pos := player_pos + move_vector * PLAYER_SPEED * delta
	if next_pos.x > 40 and next_pos.x < WORLD_SIZE.x - 40 and next_pos.y > 40 and next_pos.y < WORLD_SIZE.y - 40:
		player_pos = next_pos
	var camera := get_viewport().get_camera_2d()
	if camera:
		camera.position = player_pos
	if enemy_hp > 0:
		var toward := player_pos - enemy_pos
		if toward.length() > 55:
			enemy_pos += toward.normalized() * ENEMY_SPEED * delta
		elif randf() < 0.012:
			health = maxi(0, health - 5)
			message = "¡La criatura se acerca! Mantén la distancia."
			message_time = 2.0
	if message_time > 0:
		message_time -= delta
	else:
		message = ""
	_update_hud()
	queue_redraw()

func _draw() -> void:
	draw_rect(Rect2(Vector2.ZERO, WORLD_SIZE), Color("263b32"))
	for i in range(8):
		var p := Vector2(120 + i * 270, 240 + (i % 3) * 260)
		draw_circle(p, 95, Color(0.20, 0.32, 0.26, 0.55))
	draw_rect(Rect2(Vector2(520, 300), Vector2(560, 420)), Color("465047"), false, 8)
	draw_rect(Rect2(Vector2(570, 350), Vector2(460, 320)), Color("596052"))
	draw_rect(Rect2(Vector2(780, 390), Vector2(150, 110)), Color("806b4e"))
	draw_rect(Rect2(Vector2(770, 375), Vector2(170, 28)), Color("403a32"))
	draw_rect(Rect2(Vector2(835, 440), Vector2(38, 60)), Color("302b26"))
	for tree in trees:
		draw_circle(tree + Vector2(5, 9), 30, Color(0, 0, 0, 0.22))
		draw_circle(tree, 31, Color("172820"))
		draw_circle(tree + Vector2(-7, -8), 22, Color("31513a"))
	for crate in crates:
		draw_rect(Rect2(crate - Vector2(19, 15), Vector2(38, 30)), Color("a87945"))
		draw_line(crate + Vector2(-17, -12), crate + Vector2(17, 12), Color("5a3d2c"), 4)
		draw_line(crate + Vector2(17, -12), crate + Vector2(-17, 12), Color("5a3d2c"), 4)
	if enemy_hp > 0:
		draw_circle(enemy_pos + Vector2(0, 8), 25, Color(0, 0, 0, 0.25))
		draw_circle(enemy_pos, 23, Color("8d5149"))
		draw_circle(enemy_pos + Vector2(-8, -4), 5, Color("e9c9a0"))
		draw_circle(enemy_pos + Vector2(8, -4), 5, Color("e9c9a0"))
	draw_circle(player_pos + Vector2(0, 10), 20, Color(0, 0, 0, 0.25))
	draw_circle(player_pos, 19, Color("d5bd8a"))
	draw_circle(player_pos + Vector2(0, -5), 12, Color("405c68"))
	draw_rect(Rect2(Vector2.ZERO, WORLD_SIZE), Color("111a16"), false, 12)

func _on_joystick_input(event: InputEvent) -> void:
	if event is InputEventScreenTouch:
		if event.pressed and event.position.x < 280:
			joystick_id = event.index
			_update_joystick(event.position)
		elif not event.pressed and event.index == joystick_id:
			joystick_id = -1
			joystick_vector = Vector2.ZERO
	elif event is InputEventScreenDrag and event.index == joystick_id:
		_update_joystick(event.position)
	elif event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
		if event.pressed and event.position.x < 280:
			joystick_id = 0
			_update_joystick(event.position)
		else:
			joystick_id = -1
			joystick_vector = Vector2.ZERO
	elif event is InputEventMouseMotion and joystick_id == 0 and Input.is_mouse_button_pressed(MOUSE_BUTTON_LEFT):
		_update_joystick(event.position)

func _update_joystick(pos: Vector2) -> void:
	joystick_vector = ((pos - joystick_origin) / 78.0).limit_length(1.0)

func _attack() -> void:
	if enemy_hp <= 0:
		message = "La zona está despejada por ahora."
	elif player_pos.distance_to(enemy_pos) < 125:
		enemy_hp -= 1
		message = "¡Defensa acertada!"
		if enemy_hp <= 0:
			message = "Amenaza neutralizada. Puedes explorar."
	else:
		message = "Acércate un poco más para defenderte."
	message_time = 2.5

func _gather() -> void:
	var closest := Vector2.ZERO
	var best := 100000.0
	for c in crates:
		var d := player_pos.distance_to(c)
		if d < best:
			best = d
			closest = c
	if best < 115:
		crates.erase(closest)
		wood += 3
		supplies += 1
		message = "Encontraste 3 maderas y 1 suministro."
	else:
		message = "No hay cajas cerca. Explora el refugio."
	message_time = 2.5

func _update_hud() -> void:
	if is_instance_valid(status_label):
		status_label.text = "SALUD %d   |   MADERA %d   |   SUMINISTROS %d" % [health, wood, supplies]
	if is_instance_valid(message_label):
		message_label.text = message
