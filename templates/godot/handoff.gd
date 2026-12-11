# Handoff for Godot 4 (desktop builds), template version 0.1 (MIT licence).
# https://github.com/ensapra/handoff-spec
#
# Add this script as an autoload named Handoff, first in the list. When the launcher started
# the game for a command, it runs it and quits with the exit code. Put "--headless" first in the
# command's arguments in handoff.json so no window opens:
#   "export": ["--headless", "--export-saves", "{file}"]
# Your save folders. The archive layout (0/, 1/, ... one folder each) is this template's choice;
# any layout works as long as import reads what export wrote.
# Android: Godot's Android export needs the Kotlin activity from templates/android instead.
extends Node

const SAVE_PLACES: Array[String] = ["user://saves"]
# Settings files to carry between devices (leave out machine-specific ones). Empty = not offered.
const SETTINGS_FILES: Array[String] = ["user://settings.cfg"]

const GC_OK := 0
const GC_NOTHING := 2
const GC_UNSUPPORTED := 3
const GC_INVALID := 4
const GC_FAILED := 1
const GC_MISSING := 5
const GC_BUSY := 6

func _ready() -> void:
	var args := OS.get_cmdline_args() + OS.get_cmdline_user_args()
	var code := -1
	var commands := ["--export-saves", "--import-saves", "--import-bios", "--export-settings",
		"--import-settings", "--saves-info", "--ready"]
	if commands.any(func(c): return args.has(c)) and game_running():
		printerr("The game is running.")
		code = GC_BUSY
	elif _arg(args, "--export-saves") != "":
		code = export_saves(_arg(args, "--export-saves"))
	elif _arg(args, "--import-saves") != "":
		code = import_saves(_arg(args, "--import-saves"))
	elif _arg(args, "--import-bios") != "":
		code = import_file("bios", _arg(args, "--import-bios"))
	elif _arg(args, "--export-settings") != "":
		code = export_settings(_arg(args, "--export-settings"))
	elif _arg(args, "--import-settings") != "":
		code = import_settings(_arg(args, "--import-settings"))
	elif args.has("--saves-info"):
		code = saves_info()
	elif args.has("--ready"):
		code = check_ready()
	if code >= 0:
		get_tree().quit(code)

func game_running() -> bool:
	# YOUR CODE: return true while another copy of the game is open, e.g. a lock file the game
	# holds open while it runs. Commands are then refused with GC_BUSY and change nothing.
	return false

func _arg(args: PackedStringArray, flag: String) -> String:
	var i := args.find(flag)
	return args[i + 1] if i >= 0 and i + 1 < args.size() else ""

func export_saves(path: String) -> int:
	var zip := ZIPPacker.new()
	if zip.open(path) != OK:
		return GC_FAILED
	var count := 0
	for i in SAVE_PLACES.size():
		count += _pack(zip, ProjectSettings.globalize_path(SAVE_PLACES[i]), str(i))
	zip.close()
	return GC_OK if count > 0 else GC_NOTHING

func _pack(zip: ZIPPacker, dir_path: String, prefix: String) -> int:
	var dir := DirAccess.open(dir_path)
	if dir == null:
		return 0
	var count := 0
	for f in dir.get_files():
		zip.start_file(prefix + "/" + f)
		zip.write_file(FileAccess.get_file_as_bytes(dir_path.path_join(f)))
		zip.close_file()
		count += 1
	for d in dir.get_directories():
		count += _pack(zip, dir_path.path_join(d), prefix + "/" + d)
	return count

func import_saves(path: String) -> int:
	var zip := ZIPReader.new()
	if zip.open(path) != OK:
		return GC_INVALID
	var names := zip.get_files()
	if names.size() > 4000:
		return GC_INVALID
	# Check every name first, so a bad archive changes nothing.
	for n in names:
		var parts := n.split("/")
		if n.ends_with("/"):
			continue
		if parts.size() < 2 or not parts[0].is_valid_int() or int(parts[0]) >= SAVE_PLACES.size() \
				or parts.has("..") or parts.has("") or n.contains("\\"):
			return GC_INVALID
	# Unpack to <place>.handoff-new, then swap.
	for i in SAVE_PLACES.size():
		var tmp := ProjectSettings.globalize_path(SAVE_PLACES[i]) + ".handoff-new"
		_remove(tmp)
		DirAccess.make_dir_recursive_absolute(tmp)
	for n in names:
		if n.ends_with("/"):
			continue
		var parts := n.split("/")
		var target := ProjectSettings.globalize_path(SAVE_PLACES[int(parts[0])]) + ".handoff-new/" + "/".join(parts.slice(1))
		DirAccess.make_dir_recursive_absolute(target.get_base_dir())
		var f := FileAccess.open(target, FileAccess.WRITE)
		if f == null:
			return GC_FAILED
		f.store_buffer(zip.read_file(n))
		f.close()
	zip.close()
	for i in SAVE_PLACES.size():
		var place := ProjectSettings.globalize_path(SAVE_PLACES[i])
		_remove(place + ".handoff-old")
		if DirAccess.dir_exists_absolute(place):
			DirAccess.rename_absolute(place, place + ".handoff-old")
		if DirAccess.rename_absolute(place + ".handoff-new", place) != OK:
			DirAccess.rename_absolute(place + ".handoff-old", place)
			return GC_FAILED
		_remove(place + ".handoff-old")
	return GC_OK

func export_settings(path: String) -> int:
	if SETTINGS_FILES.is_empty():
		return GC_UNSUPPORTED
	var zip := ZIPPacker.new()
	if zip.open(path) != OK:
		return GC_FAILED
	for f in SETTINGS_FILES:
		if FileAccess.file_exists(f):
			zip.start_file(f.get_file())
			zip.write_file(FileAccess.get_file_as_bytes(f))
			zip.close_file()
	zip.close()
	return GC_OK

func import_settings(path: String) -> int:
	if SETTINGS_FILES.is_empty():
		return GC_UNSUPPORTED
	var zip := ZIPReader.new()
	if zip.open(path) != OK:
		return GC_INVALID
	for f in SETTINGS_FILES:
		var name := f.get_file()
		if zip.file_exists(name):
			# Write next to the old file, then swap, so a failure keeps the old settings.
			var tmp := f + ".handoff-new"
			var out := FileAccess.open(tmp, FileAccess.WRITE)
			if out == null:
				return GC_FAILED
			out.store_buffer(zip.read_file(name))
			out.close()
			DirAccess.rename_absolute(ProjectSettings.globalize_path(tmp), ProjectSettings.globalize_path(f))
	zip.close()
	return GC_OK

func saves_info() -> int:
	var newest := 0
	var size := 0
	var files := 0
	for place in SAVE_PLACES:
		var r := _scan(ProjectSettings.globalize_path(place))
		newest = max(newest, r[0]); size += r[1]; files += r[2]
	var modified = null if files == 0 else Time.get_datetime_string_from_unix_time(newest) + "Z"
	print(JSON.stringify({"modified": modified, "size": size, "files": files}))
	return GC_OK

func _scan(dir_path: String) -> Array:
	var dir := DirAccess.open(dir_path)
	if dir == null:
		return [0, 0, 0]
	var out := [0, 0, 0]
	for f in dir.get_files():
		var p := dir_path.path_join(f)
		out[0] = max(out[0], FileAccess.get_modified_time(p))
		var fa := FileAccess.open(p, FileAccess.READ)
		if fa:
			out[1] += fa.get_length()
		out[2] += 1
	for d in dir.get_directories():
		var r := _scan(dir_path.path_join(d))
		out[0] = max(out[0], r[0]); out[1] += r[1]; out[2] += r[2]
	return out

func check_ready() -> int:
	# YOUR CODE: list the ids (from "files" in handoff.json) of anything still missing.
	var missing: Array[String] = []
	if missing.is_empty():
		return GC_OK
	print(JSON.stringify({"missing": missing}))
	return GC_MISSING

func import_file(what: String, path: String) -> int:
	# YOUR CODE: copy `path` where your game needs it, e.g. user://bios/
	return GC_UNSUPPORTED

func _remove(path: String) -> void:
	var dir := DirAccess.open(path)
	if dir == null:
		return
	for f in dir.get_files():
		dir.remove(f)
	for d in dir.get_directories():
		_remove(path.path_join(d))
	DirAccess.remove_absolute(path)
