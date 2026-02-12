package grep.net.http;

/**
 * Created by Mashi on 10/3/2014.
 */

import grep.helper.StringHelper;
import grep.log.Logs;
import monster.controller.AHandler;
import monster.controller.HeroTextHandler;
import monster.protocol.CommonProto;
import monster.server.IAction;
import org.jboss.netty.buffer.ChannelBuffer;
import org.jboss.netty.buffer.ChannelBuffers;
import org.jboss.netty.channel.*;
import org.jboss.netty.handler.codec.http.DefaultHttpResponse;
import org.jboss.netty.handler.codec.http.HttpChunk;
import org.jboss.netty.handler.codec.http.HttpRequest;
import org.jboss.netty.handler.codec.http.HttpResponse;
import protocol.Pbmethod;

import java.io.ByteArrayOutputStream;
import java.net.InetSocketAddress;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.jboss.netty.handler.codec.http.HttpHeaders.Names.CONTENT_LENGTH;
import static org.jboss.netty.handler.codec.http.HttpHeaders.Names.CONTENT_TYPE;
import static org.jboss.netty.handler.codec.http.HttpHeaders.is100ContinueExpected;
import static org.jboss.netty.handler.codec.http.HttpResponseStatus.CONTINUE;
import static org.jboss.netty.handler.codec.http.HttpResponseStatus.OK;
import static org.jboss.netty.handler.codec.http.HttpVersion.HTTP_1_1;

public class HttpRequestHandler extends SimpleChannelUpstreamHandler {

    private HttpRequest request;
    private boolean readingChunks;
    /**
     * Buffer that stores the response content
     */
    private final StringBuilder buf = new StringBuilder();
    private String uri = "", ip = "";
    private final ByteArrayOutputStream bos = new ByteArrayOutputStream();

    @Override
    public void messageReceived(ChannelHandlerContext ctx, MessageEvent e) throws Exception {
        if (!readingChunks) {
            HttpRequest request = this.request = (HttpRequest) e.getMessage();
            this.uri = request.getUri();
            this.ip = request.getHeader("X-Real-IP");
            if (StringHelper.isEmpty(this.ip)) {
                this.ip = ((InetSocketAddress) ctx.getChannel().getRemoteAddress()).getAddress().toString();
                if (this.ip.startsWith("/")) this.ip = this.ip.substring(1);
            }
            if (is100ContinueExpected(request)) {
                send100Continue(e);
            }
            this.textData = null;
            this.responseData.clear();
            this.bos.reset();
//            buf.setLength(0);
//            buf.append("WELCOME TO THE WILD WILD WEB SERVER\r\n");
//            buf.append("===================================\r\n");
//
//            buf.append("VERSION: " + request.getProtocolVersion() + "\r\n");
//            buf.append("HOSTNAME: " + getHost(request, "unknown") + "\r\n");
//            buf.append("REQUEST_URI: " + request.getUri() + "\r\n\r\n");
//
//            for (Map.Entry<String, String> h : request.getHeaders()) {
//                buf.append("HEADER: " + h.getKey() + " = " + h.getValue() + "\r\n");
//            }
//            buf.append("\r\n");

//            QueryStringDecoder queryStringDecoder = new QueryStringDecoder(request.getUri());
//            Map<String, List<String>> params = queryStringDecoder.getParameters();
//            if (!params.isEmpty()) {
//                for (Entry<String, List<String>> p : params.entrySet()) {
//                    String key = p.getKey();
//                    List<String> vals = p.getValue();
//                    for (String val : vals) {
//                        buf.append("PARAM: " + key + " = " + val + "\r\n");
//                    }
//                }
//                buf.append("\r\n");
//            }

            if (request.isChunked()) {
                readingChunks = true;
            } else {
                ChannelBuffer content = request.getContent();
                if (content.readable()) {
                    byte[] data = new byte[content.readableBytes()];
                    content.readBytes(data);
//                    buf.append("CONTENT: " + content.toString(CharsetUtil.UTF_8) + "\r\n");
                    bos.write(data);
                }
                processRequest(ctx.getChannel(), uri, bos.toByteArray());
                writeResponse(e);
            }
        } else {
            HttpChunk chunk = (HttpChunk) e.getMessage();
            if (chunk.isLast()) {
                readingChunks = false;
//                buf.append("END OF CONTENT\r\n");
//
//                HttpChunkTrailer trailer = (HttpChunkTrailer) chunk;
//                if (!trailer.getHeaderNames().isEmpty()) {
//                    buf.append("\r\n");
//                    for (String name : trailer.getHeaderNames()) {
//                        for (String value : trailer.getHeaders(name)) {
//                            buf.append("TRAILING HEADER: " + name + " = " + value + "\r\n");
//                        }
//                    }
//                    buf.append("\r\n");
//                }
                processRequest(ctx.getChannel(), uri, bos.toByteArray());
                writeResponse(e);
            } else {
                bos.write(chunk.getContent().array());
//                buf.append("CHUNK: " + chunk.getContent().toString(CharsetUtil.UTF_8) + "\r\n");
            }
        }
    }

    private void writeResponse(MessageEvent e) {
        byte[] data = getResponse();
        // Decide whether to close the connection or not.

        // Build the response object.
        HttpResponse response = new DefaultHttpResponse(HTTP_1_1, OK);
        boolean keepAlive = true;// HttpHeaders.isKeepAlive(response);//isKeepAlive(request);
//        response.setContent(ChannelBuffers.copiedBuffer(buf.toString(), CharsetUtil.UTF_8));
//        System.out.println("Length ===== " + getResponse().length);
        response.setContent(ChannelBuffers.copiedBuffer(data));
        response.setHeader(CONTENT_TYPE, "application/json");

        if (keepAlive) {
            // Add 'Content-Length' header only for a keep-alive connection.
            response.setHeader(CONTENT_LENGTH, response.getContent().readableBytes());
//            HttpHeaders.setKeepAlive(response, true);
        }

        // Encode the cookie.
//        String cookieString = request.getHeader(COOKIE);
//        if (cookieString != null) {
//            CookieDecoder cookieDecoder = new CookieDecoder();
//            Set<Cookie> cookies = cookieDecoder.decode(cookieString);
//            if (!cookies.isEmpty()) {
//                // Reset the cookies if necessary.
//                CookieEncoder cookieEncoder = new CookieEncoder(true);
//                for (Cookie cookie : cookies) {
//                    cookieEncoder.addCookie(cookie);
//                }
//                response.addHeader(SET_COOKIE, cookieEncoder.encode());
//            }
//        }

        // Write the response.
        if (e.getChannel().isWritable()) {
            ChannelFuture future = e.getChannel().write(response);
            // Close the non-keep-alive connection after the write operation is done.
            if (!keepAlive) {
                future.addListener(ChannelFutureListener.CLOSE);
            }
        } else e.getChannel().close();
    }

    private void send100Continue(MessageEvent e) {
        HttpResponse response = new DefaultHttpResponse(HTTP_1_1, CONTINUE);
        e.getChannel().write(response);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, ExceptionEvent e) throws Exception {
        e.getCause().printStackTrace();
        e.getChannel().close();
    }

    //region handler
    String textData;
    Pbmethod.ResponseData.Builder responseData = Pbmethod.ResponseData.newBuilder();
    public static Map<Integer, AHandler> mHandler = new HashMap<>();
    static Map<String, Integer> mSession = new HashMap<>();

    void processRequest(Channel channel, String uri, byte[] requestData) {
        if (uri.startsWith("/admin/")) handleTextRequest(channel, uri, requestData);
        else if (uri.startsWith("/hero/")) handleTextHero(channel, uri, requestData);
        else if (uri.startsWith("/boss/")) {
            AHandler handler = mHandler.get(IAction.BOSS_SERVER_STATUS).newInstance();
            handler.setResponse(responseData);
            textData = handler.handleText(channel.getRemoteAddress(), uri, requestData);
        } else handleBinaryRequest(channel, requestData);
    }

    void handleTextRequest(Channel channel, String uri, byte[] requestData) {
        textData = mHandler.get(10000).newInstance().handleText(channel.getRemoteAddress(), uri, requestData);
    }

    void handleTextHero(Channel channel, String uri, byte[] requestData) {
        HeroTextHandler heroHandler = (HeroTextHandler) mHandler.get(9000).newInstance();
        textData = heroHandler.handleText(channel.getRemoteAddress(), uri, requestData);
    }

    void handleBinaryRequest(Channel channel, byte[] requestData) {
        try {
            Pbmethod.RequestData rq = CommonProto.parseRequestData(requestData);
            String session = rq.getSession();
//            Logs.warn("session = " + session);
            SlowLogRequest2.getInstance().handleBinary(ip, session, rq, responseData);
        } catch (Exception ex) {
            Logs.error(ex);
        }
//        String session = null;
//        int actionId = 0;
//        boolean couldResponse = true;
//        long timeStep1 = System.currentTimeMillis();
//        long timeStep2 = System.currentTimeMillis();
//
//        try {
//            Pbmethod.RequestData rq = CommonProto.parseRequestData(requestData);
//            session = rq.getSession();
//            if (rq != null) {
//                List<Pbmethod.PbAction> actions = rq.getActionsList();
//                if (actions.size() == 1 && !allowMultiAction.contains(actions.get(0).getActionId())) {
//                    couldResponse = validateSequenceRequest(session);
//                }
//                if (couldResponse) {
//                    timeStep2 = System.currentTimeMillis();
//                    for (int i = 0; i < actions.size(); i++) {
//                        actionId = actions.get(i).getActionId();
//                        if (mHandler.containsKey(actionId)) {
//                            AHandler handler = mHandler.get(actionId).newInstance();
//                            handler.setIp(this.ip);
//                            handler.handle(responseData, rq.getSession(), actionId, actions.get(i).getData().toByteArray());
//                            handler.checkNotify();
//                            hasResponse = handler.isHasResponse();
//                        } else Logs.error("no action = " + actionId);
//                    }
//                    endRequest(session);
//                } else {
//                    for (int i = 0; i < actions.size(); i++) {
//                        actionId = actions.get(i).getActionId();
//                    }
//                    if (actionId == 204 || actionId == 207) {
//                        responseData.addAAction(CommonProto.getPbAction(0, null));
//                    }
//                }
//            }
//            long timeResponse = System.currentTimeMillis() - timeStep1;
//            if (timeResponse > 1000 || !couldResponse)
//                Logs.warn(String.format("%s -> %s -> time1=%s, time2=%s, hasResponse=" + couldResponse, this.ip, actionId, timeStep2 - timeStep1, System.currentTimeMillis() - timeStep2));
//        } catch (Exception ex) {
//            endRequest(session);
//            Logs.error(ex);
//            Logs.warn(String.format("%s -> %s -> time1=%s, time2=%s, exception=" + ex.toString(), this.ip, actionId, timeStep2 - timeStep1, System.currentTimeMillis() - timeStep2));
//        }
    }

    byte[] getResponse() {
        try {
            if (textData != null) {
                return textData.getBytes("UTF-8");
            }
        } catch (Exception ex) {
            Logs.error(ex);
            return null;
        }
        if (responseData != null) {
            return responseData.build().toByteArray();
        }
        return null;
    }

    static synchronized boolean validateSequenceRequest(String session) {
        if (session == null || session.length() == 0) {
            return true;
        }

        if (mSession.containsKey(session)) {
            return false;
        }
        mSession.put(session, 1);
        return true;
    }

    static void endRequest(String session) {
        if (session != null && session.length() > 0) {
            mSession.remove(session);
        }
    }
    //endregion
}