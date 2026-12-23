package xyz.milosworks.klib.ui.modifiers.layout

import xyz.milosworks.klib.ui.modifiers.core.Modifier

internal data object ClipsPointerModifier : Modifier.Element<ClipsPointerModifier> {
    override fun mergeWith(other: ClipsPointerModifier): ClipsPointerModifier = other
}
