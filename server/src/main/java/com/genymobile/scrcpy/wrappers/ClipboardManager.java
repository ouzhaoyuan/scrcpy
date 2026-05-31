package com.genymobile.scrcpy.wrappers;

import com.genymobile.scrcpy.FakeContext;
import com.genymobile.scrcpy.Ln;

import android.annotation.SuppressLint;
import android.content.AttributionSource;
import android.content.ClipData;
import android.content.IOnPrimaryClipChangedListener;
import android.os.Build;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Process;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * ClipboardManager that calls IClipboard AIDL directly via reflection.
 *
 * On Android 12 (API 31) and later, the system rejects clipboard calls without
 * a valid AttributionSource. We construct one synthetically that advertises the
 * "com.android.shell" package + SHELL_UID, which has the permissions the system
 * expects.
 */
public class ClipboardManager {
    private final IInterface manager;
    private Method getPrimaryClipMethod;
    private Method setPrimaryClipMethod;
    private Method addPrimaryClipChangedListenerMethod;

    public ClipboardManager(IInterface manager) {
        this.manager = manager;
    }

    public boolean isAvailable() {
        return manager != null;
    }

    private static Object getAttributionSource() {
        // AttributionSource was introduced in Android 12 (API 31)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return null;
        }
        AttributionSource.Builder b = new AttributionSource.Builder(Process.SHELL_UID);
        b.setPackageName(ServiceManager.PACKAGE_NAME);
        return b.build();
    }

    @SuppressLint("PrivateApi")
    private Method getGetPrimaryClipMethod() throws NoSuchMethodException, ClassNotFoundException {
        if (getPrimaryClipMethod == null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // Android 13+: getPrimaryClip(AttributionSource attributionSource)
                Class<?> attrSrcCls = Class.forName("android.content.AttributionSource");
                try {
                    getPrimaryClipMethod = manager.getClass().getMethod("getPrimaryClip", attrSrcCls);
                } catch (NoSuchMethodException e) {
                    // Some Android 13+ ROMs use the older signature with String + int
                    getPrimaryClipMethod = manager.getClass().getMethod("getPrimaryClip", String.class, int.class);
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // Android 12 may use AttributionSource on some ROMs, fall back to String + int
                try {
                    Class<?> attrSrcCls = Class.forName("android.content.AttributionSource");
                    getPrimaryClipMethod = manager.getClass().getMethod("getPrimaryClip", attrSrcCls);
                } catch (NoSuchMethodException e) {
                    getPrimaryClipMethod = manager.getClass().getMethod("getPrimaryClip", String.class, int.class);
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                getPrimaryClipMethod = manager.getClass().getMethod("getPrimaryClip", String.class, int.class);
            } else {
                getPrimaryClipMethod = manager.getClass().getMethod("getPrimaryClip", String.class);
            }
        }
        return getPrimaryClipMethod;
    }

    private ClipData invokeGetPrimaryClip() throws InvocationTargetException, IllegalAccessException, NoSuchMethodException, ClassNotFoundException {
        Method method = getGetPrimaryClipMethod();
        Class<?>[] paramTypes = method.getParameterTypes();
        if (paramTypes.length == 1 && paramTypes[0].getName().equals("android.content.AttributionSource")) {
            return (ClipData) method.invoke(manager, getAttributionSource());
        }
        if (paramTypes.length == 2) {
            return (ClipData) method.invoke(manager, ServiceManager.PACKAGE_NAME, ServiceManager.USER_ID);
        }
        return (ClipData) method.invoke(manager, ServiceManager.PACKAGE_NAME);
    }

    @SuppressLint("PrivateApi")
    private Method getSetPrimaryClipMethod() throws NoSuchMethodException, ClassNotFoundException {
        if (setPrimaryClipMethod == null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Class<?> attrSrcCls = Class.forName("android.content.AttributionSource");
                try {
                    setPrimaryClipMethod = manager.getClass().getMethod("setPrimaryClip", ClipData.class, attrSrcCls);
                } catch (NoSuchMethodException e) {
                    setPrimaryClipMethod = manager.getClass().getMethod("setPrimaryClip", ClipData.class, String.class, int.class);
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                try {
                    Class<?> attrSrcCls = Class.forName("android.content.AttributionSource");
                    setPrimaryClipMethod = manager.getClass().getMethod("setPrimaryClip", ClipData.class, attrSrcCls);
                } catch (NoSuchMethodException e) {
                    setPrimaryClipMethod = manager.getClass().getMethod("setPrimaryClip", ClipData.class, String.class, int.class);
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                setPrimaryClipMethod = manager.getClass().getMethod("setPrimaryClip", ClipData.class, String.class, int.class);
            } else {
                setPrimaryClipMethod = manager.getClass().getMethod("setPrimaryClip", ClipData.class, String.class);
            }
        }
        return setPrimaryClipMethod;
    }

    private void invokeSetPrimaryClip(ClipData clipData)
            throws InvocationTargetException, IllegalAccessException, NoSuchMethodException, ClassNotFoundException {
        Method method = getSetPrimaryClipMethod();
        Class<?>[] paramTypes = method.getParameterTypes();
        if (paramTypes.length == 2 && paramTypes[1].getName().equals("android.content.AttributionSource")) {
            method.invoke(manager, clipData, getAttributionSource());
        } else if (paramTypes.length == 3) {
            method.invoke(manager, clipData, ServiceManager.PACKAGE_NAME, ServiceManager.USER_ID);
        } else {
            method.invoke(manager, clipData, ServiceManager.PACKAGE_NAME);
        }
    }

    @SuppressLint("PrivateApi")
    private Method getAddPrimaryClipChangedListenerMethod() throws NoSuchMethodException, ClassNotFoundException {
        if (addPrimaryClipChangedListenerMethod == null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Class<?> attrSrcCls = Class.forName("android.content.AttributionSource");
                try {
                    addPrimaryClipChangedListenerMethod = manager.getClass().getMethod(
                            "addPrimaryClipChangedListener", IOnPrimaryClipChangedListener.class, attrSrcCls);
                } catch (NoSuchMethodException e) {
                    addPrimaryClipChangedListenerMethod = manager.getClass().getMethod(
                            "addPrimaryClipChangedListener", IOnPrimaryClipChangedListener.class, String.class, int.class);
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                addPrimaryClipChangedListenerMethod = manager.getClass().getMethod(
                        "addPrimaryClipChangedListener", IOnPrimaryClipChangedListener.class, String.class, int.class);
            } else {
                addPrimaryClipChangedListenerMethod = manager.getClass().getMethod(
                        "addPrimaryClipChangedListener", IOnPrimaryClipChangedListener.class, String.class);
            }
        }
        return addPrimaryClipChangedListenerMethod;
    }

    private void invokeAddPrimaryClipChangedListener(IOnPrimaryClipChangedListener listener)
            throws InvocationTargetException, IllegalAccessException, NoSuchMethodException, ClassNotFoundException {
        Method method = getAddPrimaryClipChangedListenerMethod();
        Class<?>[] paramTypes = method.getParameterTypes();
        if (paramTypes.length == 2 && paramTypes[1].getName().equals("android.content.AttributionSource")) {
            method.invoke(manager, listener, getAttributionSource());
        } else if (paramTypes.length == 3) {
            method.invoke(manager, listener, ServiceManager.PACKAGE_NAME, ServiceManager.USER_ID);
        } else {
            method.invoke(manager, listener, ServiceManager.PACKAGE_NAME);
        }
    }

    public CharSequence getText() {
        try {
            ClipData clipData = invokeGetPrimaryClip();
            if (clipData == null || clipData.getItemCount() == 0) {
                return null;
            }
            return clipData.getItemAt(0).getText();
        } catch (Throwable e) {
            Ln.e("getPrimaryClip failed", e);
            return null;
        }
    }

    public boolean setText(CharSequence text) {
        try {
            ClipData clipData = ClipData.newPlainText(null, text);
            invokeSetPrimaryClip(clipData);
            return true;
        } catch (Throwable e) {
            Ln.e("setPrimaryClip failed", e);
            return false;
        }
    }

    public boolean addPrimaryClipChangedListener(IOnPrimaryClipChangedListener listener) {
        try {
            invokeAddPrimaryClipChangedListener(listener);
            return true;
        } catch (Throwable e) {
            Ln.e("addPrimaryClipChangedListener failed", e);
            return false;
        }
    }

    public boolean removePrimaryClipChangedListener(IOnPrimaryClipChangedListener listener) {
        // Not used in practice
        return false;
    }
}
