package monster.service.aop;

import monster.dao.mapping.UserEntity;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class AppAspect {
    public static void main(String[] args) throws Exception {
//        String[] s = "#a.b".split("\\.");
//        System.out.println("a.b".contains("\\."));
//        System.out.println(s[0]);
//        System.out.println(s[1]);
//        UserEntity user = new UserEntity();
//        user.setId(1);
//
//        System.out.println(user.getClass().getFields().length);
//        for (Field declaredField : user.getClass().getDeclaredFields()) {
////            System.out.println(declaredField.getName() + " " + declaredField.getType() + " " + declaredField.get(user));
//        }
//        for (Method method : user.getClass().getMethods()) {
//            if (method.getName().contains("getId")) {
//                System.out.println(method.getName());
//                System.out.println(method.invoke(user));
//            }
//        }
//
//
//
//        for (Field field : user.getClass().getFields()) {
//            System.out.println(field.getName() + " " + field.getGenericType());
//        }
//
//        Field field = user.getClass().getField("id");
//        System.out.println(field.getName());
//        System.out.println(field.getGenericType());
//        System.out.println();

        UserEntity user = new UserEntity();
        user.setId(1);

        SayHello hello = new SayHello();

        long curTime = System.currentTimeMillis();
        hello.hello(user);
        System.out.println(System.currentTimeMillis() - curTime);

        curTime = System.currentTimeMillis();
        hello.hello(user);
        System.out.println(System.currentTimeMillis() - curTime);
    }
}
