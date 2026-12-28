package h.Hchat.hooks.core

import java.lang.reflect.Member

/**
 * 兼容上游分支的 Hook 回调接口，便于按功能移植上游代码。
 * 实际挂载仍走本仓库的 libxposed 102 HookRegistry / MethodHook。
 */
interface HookParam {
    val executable: Member?
    val thisObject: Any?
    val args: Array<Any?>
    var result: Any?
    var throwable: Throwable?
    val hasThrowable: Boolean get() = throwable != null

    fun getObjectExtra(key: String): Any? = null
    fun setObjectExtra(key: String, value: Any?) {}
}

interface HookCallback {
    fun before(param: HookParam) {}
    fun after(param: HookParam) {}
}

internal class MethodHookParamAdapter(
    private val param: MethodHook.MethodHookParam
) : HookParam {
    override val executable: Member? get() = param.method
    override val thisObject: Any? get() = param.thisObject
    override val args: Array<Any?> get() = param.args

    override var result: Any?
        get() = param.getResult()
        set(value) = param.setResult(value)

    override var throwable: Throwable?
        get() = param.getThrowable()
        set(value) = param.setThrowable(value)

    override val hasThrowable: Boolean get() = param.hasThrowable()

    override fun getObjectExtra(key: String): Any? = param.getObjectExtra(key)

    override fun setObjectExtra(key: String, value: Any?) = param.setObjectExtra(key, value)
}
