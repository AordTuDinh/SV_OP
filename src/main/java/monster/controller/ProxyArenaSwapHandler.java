//package monster.controller;
//
//import grep.helper.StringHelper;
//import grep.log.Logs;
//import monster.config.CfgArenaSwap;
//import monster.dao.mapping.UserArenaSwapEntity;
//import monster.protocol.CommonProto;
//import net.k2.grpc.PbProxyAction;
//import net.k2.grpc.PbProxyResponse;
//
//public class ProxyArenaSwapHandler extends ProxyHandler {
//    private static ProxyArenaSwapHandler singleInstance = null;
//
//    private ProxyArenaSwapHandler(int userId, int serverId, long power) {
//        super();
//        this.userId = userId;
//        this.serverId = serverId;
//        this.power = power;
//    }
//
//    public static ProxyArenaSwapHandler getInstance(int userId, int serverId, long power) {
//        if (singleInstance == null)
//            singleInstance = new ProxyArenaSwapHandler(userId, serverId, power);
//
//        return singleInstance;
//    }
//
//    @Override
//    public PbProxyAction handle(int actionId, byte[] requestData) {
//        try {
//            switch (actionId) {
//                case SWAP_STATUS: // done
//                    status(handler, mUser);
//                    break;
//                case SWAP_SAVE_DEFENSE_TEAM: // done
//                    saveDefenseTeam(handler, mUser, requestData);
//                    break;
//                case SWAP_TOP_RANK:
//                    topRank(handler, mUser);
//                    break;
//                case SWAP_TOP_POINT:
//                    topPoint(handler, mUser);
//                    break;
//                case SWAP_LAST_SEASON:
//                    topLastSeason(handler, mUser);
//                    break;
//                default:
//                    UserArenaSwapEntity userArena = getUserArena(handler, mUser.getUser());
//                    if (userArena != null) {
//                        if (StringHelper.isEmpty(userArena.getDefTeam()) && CfgArenaSwap.isStateSwap()) {
//                            handler.addErrResponse();
//                            return;
//                        }
//                        switch (actionId) {
//                            case SWAP_BUY_TICKET:
//                                buyTicket(handler, mUser, requestData, userArena);
//                                break;
//                            case SWAP_RECORD: // done
//                                handler.addResponse(userArena.toLogProto());
//                                break;
//                            case SWAP_FIND_OPPONENT: // done
//                                findOpponent(handler, mUser, requestData);
//                                break;
//                            case SWAP_BATTLE: // done
//                                getBattleResolve(getCluster(mUser.getUser().getServer())).battle(handler, mUser, requestData, userArena);
//                                break;
//                            case SWAP_FINAL:
//                                finalPrepared(handler, mUser);
//                                break;
//                            case SWAP_FINAL_RESULT:
//                                finalResult(handler, mUser);
//                                break;
//                            case SWAP_FINAL_NEW:
//                                finalPreparedNew(handler, mUser);
//                                break;
//                            case SWAP_BET:
//                                bet(handler, mUser, CommonProto.parseCommonVector(requestData).getALongList());
//                                break;
//                            case SWAP_BET_HISTORY:
//                                betHistory(handler, mUser);
//                                break;
//                        }
//                    }
//                    break;
//            }
//        } catch (Exception ex) {
//            Logs.error(ex);
//        }
//    }
//}
