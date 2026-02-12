package monster.protocol;

import com.google.protobuf.AbstractMessage;
import protocol.Pbmethod.*;

import java.util.Arrays;
import java.util.List;

public class CommonProto {

    public static PbAction getPbAction(int action, AbstractMessage msg) {
        PbAction.Builder builder = PbAction.newBuilder();
        builder.setActionId(action);
        if (msg != null) {
            builder.setData(msg.toByteString());
        }
        return builder.build();
    }

    public static PbAction getCommonVectorAction(int service, List<Long> aLong, List<String> aStr) {
        PbAction.Builder builder = PbAction.newBuilder();
        builder.setActionId(service);
        builder.setData(getCommonVectorProto(aLong, aStr).toByteString());
        return builder.build();
    }

    public static CommonVector getErrorMsg(String msg) {
        return getCommonVectorProto(null, Arrays.asList(msg));
    }

    public static CommonVector getCommonIntVectorProto(Integer... listInt) {
        try {
            CommonVector.Builder cmm = CommonVector.newBuilder();
            if (listInt != null) {
                for (int i = 0; i < listInt.length; i++) {
                    cmm.addALong(listInt[i]);
                }
            }
            return cmm.build();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return null;
    }

    public static CommonVector getCommonIntVectorProto(List<Integer> listInt) {
        try {
            CommonVector.Builder cmm = CommonVector.newBuilder();
            if (listInt != null) {
                for (int i = 0; i < listInt.size(); i++) {
                    cmm.addALong(listInt.get(i));
                }
            }
            return cmm.build();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return null;
    }

    public static CommonVector getCommonIntVectorProto(List<Integer> listInt, List<String> listString) {
        try {
            CommonVector.Builder cmm = CommonVector.newBuilder();
            if (listInt != null) {
                for (int i = 0; i < listInt.size(); i++) {
                    cmm.addALong(listInt.get(i));
                }
            }
            if (listString != null) {
                cmm.addAllAString(listString);
            }
            return cmm.build();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return null;
    }

    public static CommonVector getCommonVectorProto(Long... listLong) {
        try {
            CommonVector.Builder cmm = CommonVector.newBuilder();
            if (listLong != null) {
                for (int i = 0; i < listLong.length; i++) {
                    cmm.addALong(listLong[i]);
                }
            }
            return cmm.build();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return null;
    }

    public static CommonVector getCommonVectorProto(List<Long> listLong) {
        try {
            CommonVector.Builder cmm = CommonVector.newBuilder();
            if (listLong != null) {
                cmm.addAllALong(listLong);
            }
            return cmm.build();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return null;
    }

    public static CommonVector getCommonVectorProto(List<Long> listLong, List<String> listString) {
        try {
            CommonVector.Builder cmm = CommonVector.newBuilder();
            if (listLong != null) {
                cmm.addAllALong(listLong);
            }
            if (listString != null) {
                cmm.addAllAString(listString);
            }
            return cmm.build();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return null;
    }

    public static PbBattleVerify parseBattleVerify(byte[] data) {
        if (data != null) {
            try {
                return PbBattleVerify.parseFrom(data);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
        return null;
    }

    public static PbBattleResult parseBattleResult(byte[] data) {
        if (data != null) {
            try {
                return PbBattleResult.parseFrom(data);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
        return null;
    }

    public static PbBattleResult parseBattleLog(byte[] data) {
        if (data != null) {
            try {
                return PbBattleResult.parseFrom(data);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
        return null;
    }

    public static ListCommonVector parseListCommonVector(byte[] data) {
        if (data != null) {
            try {
                return ListCommonVector.parseFrom(data);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
        return null;
    }

    public static CommonVector parseCommonVector(byte[] data) {
        if (data != null) {
            try {
                return CommonVector.parseFrom(data);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
        return null;
    }

    public static PbAction parseAction(byte[] data) {
        try {
            return PbAction.parseFrom(data);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return null;
    }

    public static RequestData parseRequestData(byte[] data) {
        try {
            return RequestData.parseFrom(data);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return null;
    }

    public static ResponseData parseResponseData(byte[] data) {
        try {
            return ResponseData.parseFrom(data);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return null;
    }

}
