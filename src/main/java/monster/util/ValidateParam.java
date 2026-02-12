package monster.util;

import monster.config.lang.Lang;
import monster.controller.AHandler;

public class ValidateParam {

    public static boolean number(AHandler handler, int number) {
        if (number <= 0) {
            // handler.addErrResponse(handler.getLang(Lang.err_params));
            handler.addErrResponse(handler.getLang(Lang.err_number_positive));
            return false;
        }
        return true;
    }
}
