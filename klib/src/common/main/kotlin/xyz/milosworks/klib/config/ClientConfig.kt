package xyz.milosworks.klib.config

import dev.architectury.platform.Platform
import net.minecraft.network.chat.Component
import net.peanuuutz.tomlkt.Toml
import net.peanuuutz.tomlkt.TomlLiteral
import net.peanuuutz.tomlkt.TomlTable
import xyz.milosworks.klib.KLib
import xyz.milosworks.klib.ui.theme.ThemeData
import xyz.milosworks.klib.util.isClient
import xyz.milosworks.klib.util.toSnakeCase
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.reflect.KProperty

/**
 * The options of a mod on the client. They are saved to a file, and the player changes them in a screen that is
 * opened from the mod list.
 *
 * Each property is an option, and its key is its name in snake_case. In the screen, its name is the translation
 * of `config.<modId>.<key>`, and the text below it is the one of `config.<modId>.<key>.description`, if it
 * exists. The title is `config.<modId>.title`, or the name of the mod.
 *
 * ### Example
 * ```kotlin
 * object MyConfig : ClientConfig(MyMod.ID) {
 *     val showOverlay by boolean(true)
 *     var opacity by double(0.8, 0.0..1.0)
 * }
 * // on client init
 * MyConfig.init()
 * ```
 *
 * @property modId The mod the options belong to.
 */
abstract class ClientConfig(val modId: String) {
    internal val options = mutableListOf<ConfigOption<*>>()
    private val listeners = mutableListOf<() -> Unit>()
    private var initialized = false

    /** The file the options are saved to, `config/<modId>/client.toml`. */
    val path: Path get() = Platform.getConfigFolder().resolve(modId).resolve("client.toml")

    /** The theme the screen is drawn with, or `null` for klib's default. */
    open val theme: ThemeData? get() = null

    /** The colors of the screen's text, or `null` to take them from [theme]. */
    open val colors: ConfigColors? get() = null

    /** The text under the screen's title, or `null` for none. Defaults to the mod's own description. */
    open val description: Component?
        get() = Platform.getMod(modId).description.takeIf { it.isNotBlank() }?.let(Component::literal)

    /** An option that is on or off. The player changes it with a switch. */
    protected fun boolean(default: Boolean) = BooleanOption(default)

    /** An option with a whole number that the player writes. It is always inside of [range]. */
    protected fun int(default: Int, range: IntRange = Int.MIN_VALUE..Int.MAX_VALUE) = IntOption(default, range)

    /** An option with a decimal number that the player writes. It is always inside of [range]. */
    protected fun double(
        default: Double,
        range: ClosedFloatingPointRange<Double> = -Double.MAX_VALUE..Double.MAX_VALUE,
    ) = DoubleOption(default, range)

    /** An option with a text that the player writes. */
    protected fun string(default: String) = StringOption(default)

    /**
     * An option with one of the values of an enum. The player goes through them with a button. The name of each one
     * is the translation of `config.<modId>.<key>.<value>`, with the value in lowercase.
     */
    protected fun <E : Enum<E>> enum(default: E) = EnumOption(default)

    /** Adds the option to the config when you write `by`. Its key comes from the name of the [property]. */
    protected operator fun <O : ConfigOption<*>> O.provideDelegate(thisRef: ClientConfig, property: KProperty<*>): O {
        key = property.name.toSnakeCase()
        options += this
        return this
    }

    /**
     * Loads the options and adds the screen to the mod list, which on Fabric is the one of Mod Menu. Call it on
     * client init. On a server it does nothing.
     */
    fun init() {
        if (initialized || !isClient) return
        initialized = true
        load()
        ConfigScreen.register(this)
    }

    /**
     * Reads the options from [path], and writes it again so that it has all of them. An option that is missing or
     * not valid keeps its value. If the file can't be read, it is renamed to `client.toml.corrupted`. [init] already
     * calls it.
     */
    fun load() {
        val file = path
        if (Files.exists(file)) {
            try {
                val table = Toml.parseToTomlTable(Files.readString(file))
                options.forEach { option -> (table[option.key] as? TomlLiteral)?.let(option::read) }
            } catch (e: Exception) {
                KLib.LOGGER.error("Failed to read config {}, writing defaults. The old file was kept as .corrupted", file, e)
                runCatching {
                    Files.move(file, file.resolveSibling("${file.fileName}.corrupted"), StandardCopyOption.REPLACE_EXISTING)
                }
            }
        }
        write()
    }

    /** Writes the options to [path] and calls the listeners of [onSave]. */
    fun save() {
        write()
        listeners.forEach { it() }
    }

    /** Calls [listener] each time the options are saved, from [save] or from the screen. */
    fun onSave(listener: () -> Unit) {
        listeners += listener
    }

    private fun write() {
        val file = path
        try {
            Files.createDirectories(file.parent)
            val table = TomlTable(options.associate { it.key to it.write() })
            Files.writeString(file, Toml.encodeToString(TomlTable.serializer(), table))
        } catch (e: Exception) {
            KLib.LOGGER.error("Failed to write config {}", file, e)
        }
    }
}
