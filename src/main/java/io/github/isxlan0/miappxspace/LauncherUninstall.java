package io.github.isxlan0.miappxspace;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Runs in com.miui.home. The stock uninstall path treats every id accepted by
 * XSpaceUserHandle.isXSpaceUserId() as the single XSpace user 999 and calls
 * LauncherUtils.deletePackageAsXspaceUser(), which hardcodes 999. Module
 * clones (998..991) must uninstall only their own user, while the stock 999
 * icon and user 0 (which also clears 999) keep their original behaviour.
 */
final class LauncherUninstall {
    private static final String CONTROLLER="com.miui.home.launcher.uninstall.UninstallController";
    private static final String OBSERVER=CONTROLLER+"$DeleteObserver";
    private static final String SHORTCUT="com.miui.home.launcher.ShortcutInfo";
    private static final String UTILS="com.miui.launcher.utils.LauncherUtils";
    private static final String ANALYTICS="com.miui.home.launcher.AnalyticalDataCollector";
    private static final String TAG=ProfileHook.TAG;

    private static Method deletePackageAsUser,isUninstallValid,announceDeleted,trackDeletedShortCut;
    private static Class<?> observerClass;
    private static Field launcherField,intentField;

    static void install(ClassLoader loader){
        try{
            Class<?> utils=HookReflect.findClass(UTILS,loader);
            Method asUser=findDeleteAsUser(utils);
            if(asUser==null)throw new NoSuchMethodException(UTILS+".deletePackageAsUser");
            deletePackageAsUser=asUser;
        }catch(Throwable error){
            Hooks.log(TAG+": launcher uninstall hooks skipped: "+error);return;
        }
        try{installUninstallApp(loader);}
        catch(Throwable error){Hooks.log(TAG+": uninstallApp hook skipped: "+error);}
        try{installXspaceHelper(loader);}
        catch(Throwable error){Hooks.log(TAG+": XSpace delete helper hook skipped: "+error);}
    }

    private static void installUninstallApp(ClassLoader loader)throws Throwable{
        Class<?> controller=HookReflect.findClass(CONTROLLER,loader);
        Class<?> shortcut=HookReflect.findClass(SHORTCUT,loader);
        Method uninstall=HookReflect.findMethodExact(controller,"uninstallApp",shortcut);
        Method valid=null;
        for(Method method:controller.getDeclaredMethods()){
            if(!java.lang.reflect.Modifier.isStatic(method.getModifiers())||!method.getName().equals("isUninstallValid"))continue;
            Class<?>[] types=method.getParameterTypes();
            if(types.length==3&&types[2]==boolean.class){method.setAccessible(true);valid=method;break;}
        }
        if(valid==null)throw new NoSuchMethodException(CONTROLLER+".isUninstallValid(ItemInfo,Launcher,boolean)");
        isUninstallValid=valid;
        try{launcherField=HookReflect.field(controller,"mLauncher");}catch(Throwable ignored){}
        try{announceDeleted=findStatic(controller,"announceDeleted",1);}catch(Throwable ignored){}
        try{trackDeletedShortCut=findStatic(HookReflect.findClass(ANALYTICS,loader),"trackDeletedShortCut",1);}catch(Throwable ignored){}
        try{intentField=HookReflect.field(shortcut,"mIntent");}catch(Throwable ignored){}
        try{observerClass=HookReflect.findClass(OBSERVER,loader);}catch(Throwable ignored){}
        Hooks.hookMethod(uninstall,new HookCallback(){
            @Override protected void beforeHookedMethod(Param m){redirectUninstall(m);}
        });
        Hooks.log(TAG+": launcher uninstallApp hook ready");
    }

    private static void installXspaceHelper(ClassLoader loader)throws Throwable{
        Class<?> utils=HookReflect.findClass(UTILS,loader);
        Method helper=null;
        for(Method method:utils.getDeclaredMethods()){
            if(!java.lang.reflect.Modifier.isStatic(method.getModifiers())||!method.getName().equals("deletePackageAsXspaceUser")||method.getParameterCount()!=3)continue;
            Class<?>[] types=method.getParameterTypes();
            if(types[0]==Context.class&&types[1]==String.class){helper=method;break;}
        }
        if(helper==null)throw new NoSuchMethodException(UTILS+".deletePackageAsXspaceUser");
        helper.setAccessible(true);
        Hooks.hookMethod(helper,new HookCallback(){
            @Override protected void beforeHookedMethod(Param m){redirectXspaceHelper(m);}
        });
        Hooks.log(TAG+": launcher XSpace delete helper hook ready");
    }

    private static Method findStatic(Class<?> type,String name,int count){
        for(Method method:type.getDeclaredMethods()){
            if(!java.lang.reflect.Modifier.isStatic(method.getModifiers())||!method.getName().equals(name)||method.getParameterCount()!=count)continue;
            method.setAccessible(true);return method;
        }
        return null;
    }

    private static Method findDeleteAsUser(Class<?> utils){
        for(Method method:utils.getDeclaredMethods()){
            if(!java.lang.reflect.Modifier.isStatic(method.getModifiers())||!method.getName().equals("deletePackageAsUser")||method.getParameterCount()!=5)continue;
            Class<?>[] types=method.getParameterTypes();
            if(types[0]==Context.class&&types[1]==String.class&&types[3]==int.class&&types[4]==int.class){
                method.setAccessible(true);return method;
            }
        }
        return null;
    }

    /** Primary fix: extra clones uninstall only their own user inside uninstallApp. */
    private static void redirectUninstall(HookCallback.Param m){
        if(m.args==null||m.args.length!=1||m.args[0]==null)return;
        Object info=m.args[0];
        int id=userId(info);
        if(id==999||!ProfileRpc.extra(id))return;
        try{
            Object launcher=launcher(m.thisObject);
            if(launcher==null)throw new IllegalStateException("Launcher unavailable");
            boolean valid=Boolean.TRUE.equals(isUninstallValid.invoke(null,info,launcher,false));
            // Icons that cannot be uninstalled keep the stock hide flow, which never deletes 999.
            if(!valid)return;
            String pkg=packageName(info);
            if(pkg==null)throw new IllegalStateException("Package name unavailable");
            Object observer=observer(launcher,info);
            deletePackageAsUser.invoke(null,launcher,pkg,observer,id,4);
            if(trackDeletedShortCut!=null&&intentField!=null)try{
                if(intentField.get(info)!=null)trackDeletedShortCut.invoke(null,info);
            }catch(Throwable error){Hooks.log(TAG+": trackDeletedShortCut failed: "+error);}
            if(announceDeleted!=null)try{announceDeleted.invoke(null,info);}
            catch(Throwable error){Hooks.log(TAG+": announceDeleted failed: "+error);}
            m.setResult(Boolean.TRUE);
        }catch(Throwable error){
            // Never fall through to stock uninstallApp: it would delete user 999.
            Hooks.log(TAG+": clone uninstall redirect failed: "+error);
            m.setResult(Boolean.FALSE);
        }
    }

    /** Fallback for ROMs that call the hardcoded-999 helper from another entry point. */
    private static void redirectXspaceHelper(HookCallback.Param m){
        if(m.args==null||m.args.length!=3||m.args[2]==null)return;
        Object info=shortcutFromObserver(m.args[2]);
        if(info==null)return;
        int id=userId(info);
        if(id==999||!ProfileRpc.extra(id))return;
        String pkg=m.args[1] instanceof String?(String)m.args[1]:null;
        if(pkg==null)return;
        try{deletePackageAsUser.invoke(null,m.args[0],pkg,m.args[2],id,4);}
        catch(Throwable error){Hooks.log(TAG+": XSpace helper redirect failed: "+error);}
        finally{m.setResult(null);}
    }

    private static Object launcher(Object controller)throws Exception{
        if(launcherField!=null)return launcherField.get(controller);
        return Reflect.call(controller,"getLauncher");
    }

    private static Object observer(Object launcher,Object info){
        if(observerClass==null)return null;
        try{return HookReflect.newInstance(observerClass,launcher,info);}
        catch(Throwable error){Hooks.log(TAG+": DeleteObserver unavailable: "+error);return null;}
    }

    private static Object shortcutFromObserver(Object observer){
        try{
            Object ref=HookReflect.getObjectField(observer,"mShortcutInfoRef");
            if(ref instanceof WeakReference)return ((WeakReference<?>)ref).get();
        }catch(Throwable ignored){}
        try{
            for(Field field:observer.getClass().getDeclaredFields()){
                if(!WeakReference.class.isAssignableFrom(field.getType()))continue;
                field.setAccessible(true);
                Object value=((WeakReference<?>)field.get(observer)).get();
                if(value!=null&&userId(value)>=0)return value;
            }
        }catch(Throwable ignored){}
        return null;
    }

    private static int userId(Object info){
        try{Object value=Reflect.call(info,"getUserId");if(value instanceof Integer)return (Integer)value;}
        catch(Throwable ignored){}
        try{
            Object user=Reflect.call(info,"getUser");
            if(user!=null){Object value=Reflect.call(user,"getIdentifier");if(value instanceof Integer)return (Integer)value;}
        }catch(Throwable ignored){}
        return -1;
    }

    private static String packageName(Object info){
        try{Object value=Reflect.call(info,"getPackageName");if(value instanceof String)return (String)value;}
        catch(Throwable ignored){}
        if(intentField!=null)try{
            Object intent=intentField.get(info);
            if(intent instanceof Intent){
                ComponentName component=((Intent)intent).getComponent();
                if(component!=null)return component.getPackageName();
            }
        }catch(Throwable ignored){}
        return null;
    }
}
