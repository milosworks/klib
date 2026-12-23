package xyz.milosworks.klib.config

import net.peanuuutz.tomlkt.TomlLiteral
import net.peanuuutz.tomlkt.toBooleanOrNull
import net.peanuuutz.tomlkt.toDoubleOrNull
import net.peanuuutz.tomlkt.toIntOrNull
import kotlin.reflect.KProperty

/**
 * An option of a [ClientConfig]. You read it and change it with the property that has it.
 *
 * @property default The value it has until the player changes it.
 */
sealed class ConfigOption<T : Any>(val default: T) {
    /** The name of its property in snake_case, which is the one in the file and in the translations. */
    lateinit var key: String
        internal set

    /** Its value. A change is not in the file until [ClientConfig.save] is called. */
    var value: T = default
        set(value) {
            field = accept(value)
        }

    operator fun getValue(thisRef: Any?, property: KProperty<*>): T = value

    operator fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
        this.value = value
    }

    internal fun read(literal: TomlLiteral) {
        parse(literal)?.let { value = it }
    }

    /** Returns the value to use when it is changed to [value], for example the closest one in the range. */
    protected open fun accept(value: T): T = value

    /** Returns the value of [literal], or `null` if it is not valid for this option. */
    protected abstract fun parse(literal: TomlLiteral): T?

    internal abstract fun write(): TomlLiteral
}

/** An option that is on or off. */
class BooleanOption internal constructor(default: Boolean) : ConfigOption<Boolean>(default) {
    override fun parse(literal: TomlLiteral) = literal.toBooleanOrNull()

    override fun write() = TomlLiteral(value)
}

/** An option with a whole number. If it is changed to one outside of [range], it uses the closest one in it. */
class IntOption internal constructor(default: Int, val range: IntRange) : ConfigOption<Int>(default.coerceIn(range)) {
    override fun accept(value: Int) = value.coerceIn(range)

    override fun parse(literal: TomlLiteral) = literal.toIntOrNull()

    override fun write() = TomlLiteral(value)
}

/**
 * An option with a decimal number. If it is changed to one outside of [range], it uses the closest one in it.
 * Changing it to `NaN` or to an infinity does nothing.
 */
class DoubleOption internal constructor(
    default: Double,
    val range: ClosedFloatingPointRange<Double>,
) : ConfigOption<Double>(default.coerceIn(range)) {
    override fun accept(value: Double) = if (value.isFinite()) value.coerceIn(range) else this.value

    override fun parse(literal: TomlLiteral) = literal.toDoubleOrNull()

    override fun write() = TomlLiteral(value)
}

/** An option with a text. */
class StringOption internal constructor(default: String) : ConfigOption<String>(default) {
    override fun parse(literal: TomlLiteral) = literal.content.takeIf { literal.type == TomlLiteral.Type.String }

    override fun write() = TomlLiteral(value)
}

/** An option with one of the values of an enum. It is saved with its name in lowercase. */
class EnumOption<E : Enum<E>> internal constructor(default: E) : ConfigOption<E>(default) {
    /** The values it can have, in the order of the enum. */
    val constants: List<E> = default.declaringJavaClass.enumConstants.toList()

    internal fun select(ordinal: Int) {
        value = constants[ordinal]
    }

    override fun parse(literal: TomlLiteral) =
        constants.firstOrNull { it.name.equals(literal.content, ignoreCase = true) }

    override fun write() = TomlLiteral(value.name.lowercase())
}
