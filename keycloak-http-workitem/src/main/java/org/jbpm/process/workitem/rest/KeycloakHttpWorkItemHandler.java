/*
 * Copyright 2020 Red Hat, Inc. and/or its affiliates.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.jbpm.process.workitem.rest;

import java.io.StringReader;
import java.io.StringWriter;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import javax.xml.bind.JAXBContext;

import org.apache.http.Consts;
import org.apache.http.HttpEntity;
import org.apache.http.NameValuePair;
import org.apache.http.StatusLine;
import org.apache.http.client.entity.UrlEncodedFormEntity;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpDelete;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPatch;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.methods.HttpPut;
import org.apache.http.client.methods.HttpUriRequest;
import org.apache.http.conn.ssl.NoopHostnameVerifier;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.message.BasicNameValuePair;
import org.apache.http.util.EntityUtils;
import org.drools.core.util.StringUtils;
import org.jbpm.process.workitem.core.AbstractLogOrThrowWorkItemHandler;
import org.jbpm.process.workitem.core.util.Wid;
import org.jbpm.process.workitem.core.util.WidMavenDepends;
import org.jbpm.process.workitem.core.util.WidParameter;
import org.jbpm.process.workitem.core.util.WidResult;
import org.jbpm.process.workitem.core.util.service.WidAction;
import org.jbpm.process.workitem.core.util.service.WidAuth;
import org.jbpm.process.workitem.core.util.service.WidService;
import org.kie.api.runtime.process.WorkItem;
import org.kie.api.runtime.process.WorkItemManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Wid(widfile = "KeycloakHttp.wid", name = "KeycloakHttp", displayName = "KeycloakHttp",
        defaultHandler = "mvel: new org.jbpm.process.workitem.rest.KeycloakHttpWorkItemHandler(\"\",\"\",\"\",\"\")",
        documentation = "${artifactId}/index.html", category = "${artifactId}", icon = "defaultresticon.png",
        parameters = {
                @WidParameter(name = "Url"),
                @WidParameter(name = "Method"),
                @WidParameter(name = "ResultClass"),
                @WidParameter(name = "Content"),
                @WidParameter(name = "ContentData"),
        },
        results = {@WidResult(name = "Status", runtimeType = "java.lang.Integer"),@WidResult(name = "StatusMsg", runtimeType = "java.lang.String")},
        mavenDepends = {@WidMavenDepends(group = "${groupId}", artifact = "${artifactId}", version = "${version}")},
        serviceInfo = @WidService(
                category = "${name}", description = "${description}", keywords = "rest,call",
                action = @WidAction(title = "Perform a Rest call"),
                authinfo = @WidAuth(required = true, params = {"authUrl", "realmName","clientId","credential"}, paramsdescription = {"Keycloak Url", "Realm Name","Client Id","Client Secret"})
        ))
public class KeycloakHttpWorkItemHandler extends AbstractLogOrThrowWorkItemHandler {
    private static final Logger logger = LoggerFactory.getLogger(KeycloakHttpWorkItemHandler.class);

    private static final int DEFAULT_TOTAL_POOL_CONNECTIONS = 500;
    private static final int DEFAULT_MAX_POOL_CONNECTIONS_PER_ROUTE = 50;
    protected static final String USE_SYSTEM_PROPERTIES = "org.kie.workitem.rest.useSystemProperties";

    public static final String PARAM_AUTH_TYPE = "AuthType";
    public static final String PARAM_CONNECT_TIMEOUT = "ConnectTimeout";
    public static final String PARAM_READ_TIMEOUT = "ReadTimeout";
    public static final String PARAM_CONTENT_TYPE = "ContentType";
    public static final String PARAM_CONTENT_TYPE_CHARSET = "ContentTypeCharset";
    public static final String PARAM_HEADERS = "Headers";
    public static final String PARAM_CONTENT = "Content";
    public static final String PARAM_CONTENT_DATA = "ContentData";
    public static final String PARAM_USERNAME = "Username";
    public static final String PARAM_PASSWORD = "Password";
    public static final String PARAM_AUTHURL = "AuthUrl";
    public static final String PARAM_RESULT = "Result";
    public static final String PARAM_STATUS = "Status";
    public static final String PARAM_STATUS_MSG = "StatusMsg";
    public static final String PARAM_COOKIE = "Cookie";
    public static final String PARAM_COOKIE_PATH = "CookiePath";

    private String authUrl;
    private String realmName;
    private String clientId;
    private String credential;

    private ClassLoader classLoader;

    public KeycloakHttpWorkItemHandler() {
        super();
        this.classLoader = this.getClass().getClassLoader();
    }

    public KeycloakHttpWorkItemHandler(String authUrl, String realmName, String clientId, String credential) {
        this.realmName = System.getProperty("keycloakhttpworkitem.realmName", realmName);
        this.authUrl = System.getProperty("keycloakhttpworkitem.authUrl", authUrl) + "/realms/" + this.realmName + "/protocol/openid-connect/token";
        this.clientId = System.getProperty("keycloakhttpworkitem.clientId", clientId);
        this.credential = System.getProperty("keycloakhttpworkitem.credential", credential);
        this.classLoader = this.getClass().getClassLoader();
    }

    @Override
    public void executeWorkItem(WorkItem workItem, WorkItemManager manager) {
        try {
            // optional timeout config parameters, defaulted to 60 seconds
//			Map<String, Object> params = new HashMap<String, Object>();
//	        params.put(PARAM_CONTENT_DATA, String.join("&", "client_id="+this.clientId,"client_secret="+this.credential,"grant_type=client_credentials"));

            JsonNode token = null;
            CloseableHttpResponse response;
            try (CloseableHttpClient httpClient = createUnsafeClient()) {
                Map<String, Object> results = new HashMap<String, Object>();
                List<NameValuePair> form = new ArrayList<>();
                form.add(new BasicNameValuePair("client_id", this.clientId));
                form.add(new BasicNameValuePair("client_secret", this.credential));
                form.add(new BasicNameValuePair("grant_type", "client_credentials"));
                UrlEncodedFormEntity entity = new UrlEncodedFormEntity(form, Consts.UTF_8);

                HttpPost httpPost = new HttpPost(this.authUrl);
                httpPost.setEntity(entity);
                response = httpClient.execute(httpPost);

                StatusLine statusLine = response.getStatusLine();
                int responseCode = statusLine.getStatusCode();

                HttpEntity respEntity = response.getEntity();
                results.put(PARAM_STATUS,responseCode);
                if (responseCode >= 200 && responseCode < 300) {
                    String responseBody = EntityUtils.toString(respEntity);
                    token = new ObjectMapper().readTree(responseBody);

                } else {
                    String responseBody = EntityUtils.toString(respEntity);
                    logger.warn("Unsuccessful response from REST server (status: {}, endpoint: {}, response: {}",
                            responseCode, this.authUrl, responseBody);
                    results.put(PARAM_STATUS_MSG,
                            "endpoint " + this.authUrl + " could not be reached: " + responseBody);
                    throw new RuntimeException(results.get(PARAM_STATUS_MSG).toString());
                }
//				results.put(PARAM_STATUS, responseCode);
                logger.info("调用获取token结果{}", results);
            }

            try (CloseableHttpClient httpClient = createUnsafeClient()) {
                Map<String, Object> results = new HashMap<String, Object>();
                Map<String, Object> params = workItem.getParameters();
                String urlStr = (String) workItem.getParameter("Url");
                String method = (String) workItem.getParameter("Method");
                if (method == null) {
                    method = "GET";
                }
                String resultClass = (String) workItem.getParameter("ResultClass");
                String contentType = "application/json";

                try {
                    Object content = params.get(PARAM_CONTENT_DATA) != null ? params.get(PARAM_CONTENT_DATA)
                            : params.get(PARAM_CONTENT);
                    if (!(content instanceof String)) {
                        content = transformRequest(content, contentType);
                    }

                    logger.info("请求url:{} \n 请求内容：{}", urlStr, content);

                    HttpUriRequest request = null;

                    switch (method) {
                        case "POST":
                            HttpPost httpPost1 = new HttpPost(urlStr);
                            httpPost1.setEntity(new StringEntity((String) content, ContentType.parse(contentType)));
                            request = httpPost1;
                            break;
                        case "DELETE":
                            request = new HttpDelete(urlStr);
                            break;
                        case "PATCH":
                            HttpPatch httpPatch = new HttpPatch(urlStr);
                            httpPatch.setEntity(new StringEntity((String) content, ContentType.parse(contentType)));
                            request = httpPatch;
                            break;
                        case "PUT":
                            HttpPut httpPut = new HttpPut(urlStr);
                            httpPut.setEntity(new StringEntity((String) content, ContentType.parse(contentType)));
                            request = httpPut;
                            break;
                        default:
                            request = new HttpGet(urlStr);
                            break;
                    }

                    request.setHeader("Authorization", "Bearer " + token.get("access_token").asText());

                    response = httpClient.execute(request);

                    StatusLine statusLine = response.getStatusLine();
                    int responseCode = statusLine.getStatusCode();
                    results.put(PARAM_STATUS, responseCode);
                    HttpEntity respEntity = response.getEntity();
                    String responseBody = EntityUtils.toString(respEntity);

                    if (responseCode >= 200 && responseCode < 300) {
                        postProcessResult(responseBody, resultClass, contentType, results);
                        results.put(PARAM_STATUS_MSG, "request to endpoint " + urlStr + " successfully completed "
                                + statusLine.getReasonPhrase());
                    } else {
                        logger.warn("Unsuccessful response from REST server (status: {}, endpoint: {}, response: {}",
                                responseCode, urlStr, responseBody);
                        results.put(PARAM_STATUS_MSG, "endpoint " + urlStr + " could not be reached: " + responseBody);
                    }
                    logger.info("调用业务服务结果{}", results);

                    manager.completeWorkItem(workItem.getId(), results);
                } catch (Exception e) {
                    handleException(e);
                }
            }

        } catch (Throwable cause) {
            handleException(cause);
        }
    }

    @Override
    public void abortWorkItem(WorkItem workItem, WorkItemManager manager) {
        // TODO Auto-generated method stub

    }

    protected String transformRequest(Object data, String contentType) {
        try {
            if (contentType.toLowerCase().contains("application/json")) {
                ObjectMapper mapper = new ObjectMapper();

                return mapper.writeValueAsString(data);
            } else if (contentType.toLowerCase().contains("application/xml")) {
                StringWriter stringRep = new StringWriter();
                JAXBContext jaxbContext = JAXBContext.newInstance(new Class[]{data.getClass()});

                jaxbContext.createMarshaller().marshal(data, stringRep);

                return stringRep.toString();
            }
        } catch (Exception e) {
            throw new RuntimeException("Unable to transform request to object", e);
        }
        throw new IllegalArgumentException(
                "Unable to find transformer for content type '" + contentType + "' to handle data " + data);
    }

    protected void postProcessResult(String result, String resultClass, String contentType,
                                     Map<String, Object> results) {
        if (!StringUtils.isEmpty(resultClass) && !StringUtils.isEmpty(contentType)) {
            try {
                Class<?> clazz = Class.forName(resultClass, true, classLoader);

                Object resultObject = transformResult(clazz, contentType, result);

                results.put(PARAM_RESULT, resultObject);
            } catch (Throwable e) {
                throw new RuntimeException("Unable to transform respose to object", e);
            }
        } else {

            results.put(PARAM_RESULT, result);
        }
    }

    protected Object transformResult(Class<?> clazz, String contentType, String content) throws Exception {

        if (contentType.toLowerCase().contains("application/json")) {
            ObjectMapper mapper = new ObjectMapper();

            return mapper.readValue(content, clazz);
        } else if (contentType.toLowerCase().contains("application/xml")) {
            StringReader result = new StringReader(content);
            JAXBContext jaxbContext = JAXBContext.newInstance(new Class[]{clazz});

            return jaxbContext.createUnmarshaller().unmarshal(result);
        }
        logger.warn("Unable to find transformer for content type '{}' to handle for content '{}'", contentType,
                content);
// unknown content type, returning string representation
        return content;
    }

    public static CloseableHttpClient createUnsafeClient() throws Exception {
        // Trust all certificates
        TrustManager[] trustAllCertificates = new TrustManager[]{
                new X509TrustManager() {
                    public X509Certificate[] getAcceptedIssuers() { return null; }
                    public void checkClientTrusted(X509Certificate[] certs, String authType) {}
                    public void checkServerTrusted(X509Certificate[] certs, String authType) {}
                }
        };

        // Create an SSL context that ignores invalid certificates
        SSLContext sslContext = SSLContext.getInstance("TLS");
        sslContext.init(null, trustAllCertificates, new java.security.SecureRandom());

        // Build the HttpClient with the custom SSLContext
        return HttpClients.custom()
                .setSSLContext(sslContext)
                .setSSLHostnameVerifier(NoopHostnameVerifier.INSTANCE)
                .build();
    }

}
