package xyz.milosworks.klib.ui.modifiers.layout

import xyz.milosworks.klib.ui.modifiers.core.Modifier

internal data class LayoutWeightModifier(val weight: Float, val fill: Boolean) :
    Modifier.Element<LayoutWeightModifier> {
    init {
        require(weight > 0f) { "invalid weight $weight; must be greater than zero" }
    }

    override fun mergeWith(other: LayoutWeightModifier): LayoutWeightModifier = other
}
