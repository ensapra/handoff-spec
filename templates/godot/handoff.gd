# Game Handoff for Godot 4 (desktop builds), template version 0.1 (MIT licence).
# https://github.com/ensapra/handoff
#
# Add this script as an autoload named Handoff, first in the list. When the launcher started
# the game for a command, it runs it and quits with the exit code. Put "--headless" first in the
# command's arguments in handoff.json so no window opens:
#   "export": ["--headless", "--export-saves", "{file}"]
# Save places: one entry per saves.paths entry in handoff.json, in the same order.
# Android: Godot's Android export needs the Kotlin activity from templates/android instead.
extends Node

const SAVE_PLACES: Array[String] = ["user://saves"]

const GC_OK := 0
const GC_NOTHING := 2
const GC_UNSUPPORTED := 3
const GC_INVALID := 4
const GC_FAILED := 1

func _ready() -> void:
	var args := OS.get_cmdline_args() + OS.get_cmdline_user_args()
	var code := -1
	if _arg(args, "--export-saves") != "":
		code = export_saves(_arg(args, "--export-saves"))
	elif _arg(args, "--import-saves") != "":
		code = import_saves(_arg(args, "--import-saves"))
	elif _arg(args, "--import-bios") != "":
		code = import_file("bios", _arg(args, "--import-bios"))
	if code >= 0:
		get_tree().quit(code)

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
