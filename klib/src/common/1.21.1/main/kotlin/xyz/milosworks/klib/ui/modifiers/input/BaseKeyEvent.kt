package xyz.milosworks.klib.ui.modifiers.input

/** What a [KeyEvent] does different in each version of the game. */
abstract class BaseKeyEvent(key: KeyInput) : InputEvent(), InputModifiers by key
