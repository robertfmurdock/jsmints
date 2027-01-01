package com.zegreatrob.minreact

import js.objects.JsoDsl
import react.ChildrenBuilder
import react.ElementType
import react.FC
import react.Key
import react.Props
import react.PropsWithChildren
import react.ReactDsl
import react.ReactNode
import react.create
import react.unaryPlus
import kotlin.reflect.KClass
import kotlin.reflect.KProperty

inline fun <reified T : DataProps<T>> ntmFC(noinline function: @ReactDsl ChildrenBuilder.(T) -> Unit) = NamedTmFC(T::class, function)

class NamedTmFC<T : DataProps<T>>(private val clazz: KClass<T>, private val function: @ReactDsl ChildrenBuilder.(T) -> Unit) {

    private var fc: FC<DataPropsBridge>? = null

    operator fun getValue(t: Any?, property: KProperty<*>): FC<DataPropsBridge> = fc ?: FC { props: DataPropsBridge ->
        val newProps = ensureKotlinClassProps(props, clazz.js)
        js.objects.Object.assign(this@FC, newProps)
        this@FC.asDynamic().children = null
        function(newProps)
    }.also {
        it.asDynamic().displayName = property.name
        fc = it
    }
}

fun <T : Props> nfc(function: @ReactDsl ChildrenBuilder.(T) -> Unit) = NamedFC(function)

class NamedFC<T : Props>(private val function: @ReactDsl ChildrenBuilder.(T) -> Unit) {
    private var fc: FC<T>? = null
    operator fun <A> getValue(t: A?, property: KProperty<*>): FC<T> = fc ?: FC(function).also {
        it.asDynamic().displayName = property.name
        fc = it
    }
}

fun <P : DataProps<P>> ensureKotlinClassProps(props: DataPropsBridge, jsClass: JsClass<P>): P = if (props::class.js == jsClass) {
    props
} else {
    @Suppress("UNUSED_VARIABLE")
    val thing = jsClass
    val newProps = js("new thing()")
    js.objects.Object.assign(newProps, props)
    newProps
}.unsafeCast<P>()

interface DataProps<P : DataProps<P>> {
    val component: TMFC
}

external interface DataPropsBridge : PropsWithChildren

typealias TMFC = ElementType<DataPropsBridge>

val DataProps<*>.children get() = this.unsafeCast<PropsWithChildren>().children

fun ChildrenBuilder.children(dataProps: DataProps<*>) = +dataProps.children

fun <P : DataProps<P>> create(dataProps: DataProps<P>, block: @JsoDsl Props.() -> Unit = {}) = dataProps.component.create {
    +dataProps.unsafeCast<Props>()
    block(unsafeCast<Props>())
}

fun <D : DataProps<in D>> DataProps<in D>.create(
    key: Key? = null,
    block: @ReactDsl (ChildrenBuilder.() -> Unit) = {},
): ReactNode {
    val dataProps = this
    return component.create {
        +dataProps.unsafeCast<Props>()
        key?.let { this.key = it }

        block()
    }
}
