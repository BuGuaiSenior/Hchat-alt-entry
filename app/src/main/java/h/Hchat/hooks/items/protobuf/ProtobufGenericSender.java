package h.Hchat.hooks.items.protobuf;

import android.os.Handler;
import android.os.Looper;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

import h.Hchat.dexkit.DexFinder;
import h.Hchat.utils.HLog;
import h.Hchat.utils.KavaReflector;

final class ProtobufGenericSender {
    private static final String TAG = "[Hchat:Protobuf]";
    private final DexFinder dexFinder;
    private final ClassLoader classLoader;

    ProtobufGenericSender(DexFinder dexFinder, ClassLoader classLoader) {
        this.dexFinder = dexFinder;
        this.classLoader = classLoader;
    }

    boolean send(String uri, int cgiId, int funcId, int routeId, byte[] body,
                 ProtobufPacketRuntime.Callback callback) {
        if (!isReady()) return false;
        try {
            Object req = createRequest(cgiId, body);
            if (req == null) {
                notify(callback, false, "通用发包失败: 请求体对象构造失败");
                return false;
            }
            Object resp = KavaReflector.newInstance(KavaReflector.findConstructor(dexFinder.protobufGenericRespClass));
            Object builder = KavaReflector.newInstance(KavaReflector.findConstructor(dexFinder.protobufConfigBuilderClass));
            if (resp == null || builder == null) {
                notify(callback, false, "通用发包失败: 对象创建失败");
                return false;
            }
            writeField(builder, "a", req);
            writeField(builder, "b", resp);
            writeField(builder, "c", uri);
            writeField(builder, "d", cgiId);
            writeField(builder, "e", funcId);
            writeField(builder, "f", routeId);

            Object reqResp = buildReqResp(builder);
            if (reqResp == null) {
                notify(callback, false, "通用发包失败: ReqResp构造失败");
                return false;
            }
            return dispatch(cgiId, uri, reqResp, callback);
        } catch (Throwable e) {
            notify(callback, false, "通用发包失败: " + e.getMessage());
            return false;
        }
    }

    boolean supportsSpecificRequest(int cgiId) {
        return cgiId == 522 || cgiId == 681;
    }

    private boolean dispatch(int cgiId, String uri, Object reqResp,
                             ProtobufPacketRuntime.Callback callback) {
        Object cb = Proxy.newProxyInstance(
                classLoader,
                new Class[]{dexFinder.protobufCallbackClass},
                (proxy, method, args) -> {
                    if ("hashCode".equals(method.getName())) return System.identityHashCode(proxy);
                    if ("equals".equals(method.getName())) return proxy == (args != null && args.length > 0 ? args[0] : null);
                    if ("toString".equals(method.getName())) return "HchatProtobufCallback";
                    handleCallback(cgiId, uri, method, args, callback);
                    return 0;
                });
        Object scene;
        try {
            scene = KavaReflector.invokeOrThrow(dexFinder.protobufStaticDispatchMethod, null, reqResp, cb, false);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            notify(callback, false, "通用发包失败: Dispatch异常 " + cause.getClass().getSimpleName() + ": " + cause.getMessage());
            return false;
        } catch (Throwable e) {
            notify(callback, false, "通用发包失败: Dispatch异常 " + e.getClass().getSimpleName() + ": " + e.getMessage());
            return false;
        }
        if (scene == null) {
            notify(callback, false, "通用发包失败: 队列拒绝或未就绪(" + uri + " type=" + cgiId + ")");
            return false;
        }
        ProtobufPacketRuntime.markGenericScene(scene);
        notify(callback, true, "通用发包已发送: " + uri + " type=" + cgiId);
        return true;
    }

    String readinessReport() {
        if (dexFinder == null) return "DexFinder为空";
        StringBuilder sb = new StringBuilder();
        appendMissing(sb, "RawReq", dexFinder.protobufRawReqClass);
        appendMissing(sb, "GenericResp", dexFinder.protobufGenericRespClass);
        appendMissing(sb, "ConfigBuilder", dexFinder.protobufConfigBuilderClass);
        appendMissing(sb, "ReqResp", dexFinder.protobufReqRespClass);
        appendMissing(sb, "Callback", dexFinder.protobufCallbackClass);
        if (dexFinder.protobufCallbackClass != null && !dexFinder.protobufCallbackClass.isInterface()) {
            appendText(sb, "Callback非接口=" + dexFinder.protobufCallbackClass.getName());
        }
        appendMissing(sb, "Dispatch", dexFinder.protobufStaticDispatchMethod);
        return sb.length() == 0 ? "已就绪" : sb.toString();
    }

    boolean isReady() {
        return dexFinder != null
                && dexFinder.protobufRawReqClass != null
                && dexFinder.protobufGenericRespClass != null
                && dexFinder.protobufConfigBuilderClass != null
                && dexFinder.protobufReqRespClass != null
                && dexFinder.protobufCallbackClass != null
                && dexFinder.protobufCallbackClass.isInterface()
                && dexFinder.protobufStaticDispatchMethod != null;
    }

    private Object createRequest(int cgiId, byte[] body) {
        if (cgiId == 522 && dexFinder.protobufNewSendMsgReqClass != null) {
            return createSpecificRequest(dexFinder.protobufNewSendMsgReqClass, body);
        }
        if (cgiId == 681 && dexFinder.protobufOplogReqClass != null) {
            return createSpecificRequest(dexFinder.protobufOplogReqClass, body);
        }
        byte[] safeBody = body == null ? new byte[0] : body;
        return KavaReflector.newInstance(
                KavaReflector.findConstructor(dexFinder.protobufRawReqClass, byte[].class),
                new Object[]{safeBody});
    }

    private Object createSpecificRequest(Class<?> clazz, byte[] body) {
        if (clazz == null) return null;
        Object req = KavaReflector.newInstance(KavaReflector.findConstructor(clazz));
        if (req == null) return null;
        byte[] safeBody = body == null ? new byte[0] : body;
        if (safeBody.length == 0) return req;
        Method parseFrom = KavaReflector.findMethodRecursive(req.getClass(), "parseFrom", byte[].class);
        if (parseFrom == null) {
            HLog.e(TAG + " 请求类缺少parseFrom: class=" + clazz.getName());
            return null;
        }
        try {
            Object parsed = KavaReflector.invokeOrThrow(parseFrom, req, new Object[]{safeBody});
            if (parsed == null) {
                HLog.e(TAG + " parseFrom返回空: class=" + clazz.getName() + " len=" + safeBody.length);
                return null;
            }
            return parsed;
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            HLog.e(TAG + " parseFrom解析失败: class=" + clazz.getName() + " err=" + cause.getMessage(), cause);
            return null;
        } catch (Throwable e) {
            HLog.e(TAG + " parseFrom解析失败: class=" + clazz.getName() + " err=" + e.getMessage(), e);
            return null;
        }
    }

    private Object buildReqResp(Object builder) {
        try {
            Object value = KavaReflector.invoke(KavaReflector.findMethod(builder.getClass(), "a"), builder);
            if (value != null
                    && (dexFinder.protobufReqRespClass == null
                    || dexFinder.protobufReqRespClass.isAssignableFrom(value.getClass()))) {
                return value;
            }
        } catch (Throwable ignored) {
        }
        for (Method method : KavaReflector.declaredMethods(builder.getClass())) {
            try {
                if (method.getParameterTypes().length != 0) continue;
                if (method.getReturnType() == Void.TYPE || method.getReturnType() == void.class) continue;
                if (dexFinder.protobufReqRespClass != null
                        && !dexFinder.protobufReqRespClass.isAssignableFrom(method.getReturnType())) {
                    continue;
                }
                return KavaReflector.invoke(method, builder);
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private void handleCallback(int cgiId, String uri, Method method, Object[] args, ProtobufPacketRuntime.Callback callback) {
        if (method == null || args == null) return;
        if (!"callback".equals(method.getName())) return;
        try {
            int errType = args.length > 0 && args[0] instanceof Number ? ((Number) args[0]).intValue() : -1;
            int errCode = args.length > 1 && args[1] instanceof Number ? ((Number) args[1]).intValue() : -1;
            String errMsg = args.length > 2 ? String.valueOf(args[2]) : "";
            Object reqResp = args.length > 3 ? args[3] : null;
            byte[] bytes = extractRespBytes(reqResp);
            String json = bytes != null ? ProtoJsonCodec.toJson(bytes).toString() : "{}";
            if (errType == 0 && errCode == 0) {
                notify(callback, true, "响应: " + json);
                return;
            }
            String message = "响应失败: type=" + errType + " code=" + errCode + " msg=" + errMsg;
            if (cgiId == 681) {
                HLog.e(TAG + " Oplog回包非成功但请求已发送: uri=" + uri + " " + message);
                return;
            }
            notify(callback, false, message);
        } catch (Throwable ignored) {
        }
    }

    private byte[] extractRespBytes(Object reqResp) {
        if (reqResp == null) return null;
        try {
            Object wrapper = KavaReflector.readField(reqResp, "b");
            if (wrapper == null) {
                wrapper = KavaReflector.invoke(
                        KavaReflector.findMethodRecursive(reqResp.getClass(), "getRespObj"),
                        reqResp);
            }
            Object pb = KavaReflector.readField(wrapper, "a");
            if (pb == null) return null;
            byte[] initial = invokeByteMethod(pb, "initialProtobufBytes");
            if (initial != null) return initial;
            byte[] data = invokeByteMethod(pb, "getData");
            if (data != null) return data;
            return invokeByteMethod(pb, "toByteArray");
        } catch (Throwable ignored) {
            return null;
        }
    }

    private byte[] invokeByteMethod(Object target, String methodName) {
        if (target == null) return null;
        try {
            Method method = KavaReflector.findMethodRecursive(target.getClass(), methodName);
            if (method == null) return null;
            Object value = KavaReflector.invoke(method, target);
            return value instanceof byte[] ? (byte[]) value : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private void writeField(Object target, String name, Object value) throws Exception {
        Field field = KavaReflector.findFieldRecursive(target.getClass(), name);
        if (field == null) throw new NoSuchFieldException(name);
        if (!KavaReflector.writeField(field, target, value)) throw new IllegalAccessException(name);
    }

    private void notify(ProtobufPacketRuntime.Callback callback, boolean success, String message) {
        if (!success) HLog.e(TAG + " " + message);
        if (callback == null) return;
        new Handler(Looper.getMainLooper()).post(() -> callback.onResult(success, message));
    }

    private void appendMissing(StringBuilder sb, String name, Object value) {
        if (value != null) return;
        appendText(sb, name);
    }

    private void appendText(StringBuilder sb, String text) {
        if (sb.length() > 0) sb.append(',');
        sb.append(text);
    }
}
