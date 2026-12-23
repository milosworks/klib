package xyz.milosworks.klib.serialization

import java.util.function.IntFunction
import java.util.function.Predicate
import java.util.function.UnaryOperator

/**
 * A [MutableList] that calls [listener] after each change. It does not notice what is changed with an
 * iterator or in a `subList`.
 */
class ObservableList<T>(private val list: MutableList<T>, private val listener: (MutableList<T>) -> Unit) : MutableList<T> by list {
    override fun add(element: T): Boolean {
        return list.add(element).also { listener(list) }
    }

    override fun add(index: Int, element: T) {
        return list.add(index, element).also { listener(list) }
    }

    override fun remove(element: T): Boolean {
        return list.remove(element).also { listener(list) }
    }

    override fun removeAt(index: Int): T {
        return list.removeAt(index).also { listener(list) }
    }

    override fun addAll(elements: Collection<T>): Boolean {
        return list.addAll(elements).also { listener(list) }
    }

    override fun removeAll(elements: Collection<T>): Boolean {
        return list.removeAll(elements).also { listener(list) }
    }

    override fun set(index: Int, element: T): T {
        return list.set(index, element).also { listener(list) }
    }

    override fun clear() {
        list.clear().also { listener(list) }
    }

    override fun addAll(index: Int, elements: Collection<T>): Boolean {
        return list.addAll(index, elements).also { listener(list) }
    }

    override fun removeIf(filter: Predicate<in T>): Boolean {
        return list.removeIf(filter).also { listener(list) }
    }

    override fun retainAll(elements: Collection<T>): Boolean {
        return list.retainAll(elements).also { listener(list) }
    }

    override fun replaceAll(operator: UnaryOperator<T>) {
        list.replaceAll(operator).also { listener(list) }
    }

    override fun sort(c: Comparator<in T>?) {
        list.sortWith(c!!).also { listener(list) }
    }

    override fun addFirst(e: T) {
        list.addFirst(e).also { listener(list) }
    }

    override fun addLast(e: T) {
        list.addLast(e).also { listener(list) }
    }

    override fun removeFirst(): T {
        return list.removeFirst().also { listener(list) }
    }

    override fun removeLast(): T {
        return list.removeLast().also { listener(list) }
    }
}
