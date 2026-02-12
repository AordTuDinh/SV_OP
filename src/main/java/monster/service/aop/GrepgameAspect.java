package monster.service.aop;

import com.google.gson.Gson;
import grep.helper.StringHelper;
import grep.log.Logs;
import monster.cache.CacheStore;
import monster.cache.CacheStoreBeans;
import monster.cache.redis.JCache;
import org.apache.commons.lang3.SerializationUtils;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.CodeSignature;
import org.aspectj.lang.reflect.MethodSignature;

import java.io.Serializable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

@Aspect
public class GrepgameAspect {

    @Around("@annotation(LogExecutionTime) && execution(* *(..))")
    public Object logExecutionTime(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.currentTimeMillis();

        StringBuilder callee = new StringBuilder().append(joinPoint.getSignature().getName()).append("(");
        Object[] args = joinPoint.getArgs();
        for (int i = 0; i < args.length; i++) {
            Object arg = args[i];
            callee.append(arg).append(",");
        }
        callee.append(")");

        Object proceed = joinPoint.proceed();

        long executionTime = System.currentTimeMillis() - start;
        if (executionTime >= 1000) {
            Logs.slow(String.format("%s -> %s ms", callee, executionTime));
        }
        return proceed;
    }

    @Around("@annotation(CacheRedis) && execution(* *(..))")
    public Object cacheRedis(ProceedingJoinPoint joinPoint) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();

        CacheRedis cacheRedis = method.getAnnotation(CacheRedis.class);
        int expireTime = cacheRedis.expire();
        String name = cacheRedis.name();

        String keyCache = buildKey(joinPoint, name);
        byte[] value = JCache.getInstance().getByteValue(keyCache);
        if (value == null) {
            Object proceed = joinPoint.proceed();
            JCache.getInstance().setByteValue(keyCache, SerializationUtils.serialize((Serializable) proceed), expireTime);
//            System.out.println(String.format("cache not found, create new cache k = '%s', v = %s", keyCache, cache.get(keyCache)));
            return proceed;
        }
//        System.out.println(String.format("cache found, k = '%s', v = %s", keyCache, cache.get(keyCache)));
        return SerializationUtils.deserialize(value);
    }

    @Around("@annotation(CacheInGame) && execution(* *(..))")
    public Object cacheInGame(ProceedingJoinPoint joinPoint) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();

        CacheInGame cacheInGame = method.getAnnotation(CacheInGame.class);
        int expireTime = cacheInGame.expire();
        String name = cacheInGame.name();

        String keyCache = buildKey(joinPoint, name);
        CacheStore<String> cache = CacheStoreBeans.getCacheStoreSecond(expireTime);
        String value = cache.get(keyCache);

        if (value == null) {
            Object proceed = joinPoint.proceed();
            cache.add(keyCache, new Gson().toJson(proceed));
//            System.out.println(String.format("cache not found, create new cache k = '%s', v = %s", keyCache, cache.get(keyCache)));
            return proceed;
        }
//        System.out.println(String.format("cache found, k = '%s', v = %s", keyCache, cache.get(keyCache)));
        return new Gson().fromJson(value, signature.getReturnType());
    }

    public String buildKey(ProceedingJoinPoint joinPoint, String name) throws Exception {
        Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();

        String keyCache = "";
        if (StringHelper.isEmpty(name)) {
            keyCache = method.getName();
            for (Object arg : joinPoint.getArgs()) {
                keyCache += "_" + new Gson().toJson(arg);
            }
        } else {
            String[] keyInfo = name.substring(1).split("\\.");
            String argName = keyInfo[0], fieldName = keyInfo[1];

            int index = 0;
            CodeSignature codeSignature = (CodeSignature) joinPoint.getSignature();
            for (int i = 0; i < codeSignature.getParameterNames().length; i++) {
                if (codeSignature.getParameterNames()[i].endsWith(argName)) {
                    index = i;
                    break;
                }
            }
            Object arg = joinPoint.getArgs()[index];
            for (Field field : arg.getClass().getFields()) {
                if (field.getName().equals(fieldName)) {
                    keyCache += "_" + field.get(arg);
                    break;
                }
            }
            if (StringHelper.isEmpty(keyCache)) {
                for (Method subMethod : arg.getClass().getMethods()) {
                    if (subMethod.getName().equals("get" + fieldName.substring(0, 1).toUpperCase() + fieldName.substring(1))) {
                        keyCache += "_" + subMethod.invoke(arg);
                        break;
                    }
                }
            }
            keyCache = method.getName() + "_" + keyCache;
        }
        return keyCache;
    }

}
