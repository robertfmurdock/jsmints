package com.zegreatrob.minreact.plugin.test

import com.zegreatrob.minreact.ReactFunc
import com.zegreatrob.minreact.nfc
import react.useEffectOnce

@ReactFunc
val DestructureThing by nfc<NiceThingProps> { props ->
    val a = props.component1()
    val c = props.component3()
    +"Destructure Thing $a"
    useEffectOnce { c() }
}
