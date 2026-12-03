package de.znt.services.xmlrpc;

import com.fasterxml.jackson.core.JsonProcessingException;
import de.znt.pac.TiConfig;
import de.znt.services.base.ServiceException;
import de.znt.services.kafka.KafkaServiceImpl;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.xmlrpc.client.XmlRpcClient;
import org.apache.xmlrpc.client.XmlRpcClientConfigImpl;

import java.net.URL;
import java.util.Vector;

public class xmlRpcServiceImpl implements xmlRpcService
{
    private static final Log _logger = LogFactory.getLog(xmlRpcServiceImpl.class);
    // Constants for ePC XML-RPC configuration
    private static final String EPC_PORT = ":8000";
    private static final String RECIPE_ENDPOINT = "/epc/RPCServer";
    private static final String GEIM_ENDPOINT = "/epc/GEIMServer";
    private static final String GEIM_METHOD = "epcGEIM.executeGenericAction";
    private static final String RECIPE_METHOD = "epc.informRecipeDownload";
    private static final String ERROR_PREFIX = "99|";
    private static final char SUCCESS_CODE = '0';
    private static final String HTTP_PROTOCOL = "http://";

    /**
     * Informs ePC about recipe download by calling the remote XML-RPC service.
     *
     * @param psRecipe the recipe name (file extension will be removed if present)
     * @param psEquip the equipment identifier
     * @param psReply the reply mechanism/status
     * @param psePCReplyIP the ePC server IP address
     * @return response string from ePC system, or error message prefixed with "99|"
     * @throws ServiceException if service error occurs
     * @throws JsonProcessingException if JSON processing error occurs
     */
    @Override
    public String informRecipeDownload(String psRecipe, String psEquip, String psReply, String psePCReplyIP)
            throws ServiceException, JsonProcessingException {
        String result = "";

        try {
            // Remove file extension from recipe name if present
            int recipeExtIndex = psRecipe.lastIndexOf(".");
            String recipeNameWithoutExt = psRecipe;
            if (recipeExtIndex > 0) {
                recipeNameWithoutExt = psRecipe.substring(0, recipeExtIndex);
            }

            // Build ePC server URL and create XML-RPC client
            String epcUrl = HTTP_PROTOCOL + psePCReplyIP + EPC_PORT + RECIPE_ENDPOINT;
            XmlRpcClientConfigImpl config = new XmlRpcClientConfigImpl();
            config.setServerURL(new URL(epcUrl));

            XmlRpcClient client = new XmlRpcClient();
            client.setConfig(config);

            // Prepare parameters for XML-RPC call
            Vector<Object> params = new Vector<>();
            params.add(recipeNameWithoutExt);
            params.add(psEquip);
            params.add(psReply);
            params.add(psePCReplyIP);

            // Call remote method
            Object xmlRpcResult = client.execute(RECIPE_METHOD, params);
            result = (xmlRpcResult != null) ? xmlRpcResult.toString() : "";

            return result;
        } catch (Exception ex) {
            _logger.debug("Error: [" + ex.getMessage() + "]");
            return ERROR_PREFIX + ex.getMessage();
        }
    }

    /**
     * Private helper method to execute a generic action on the ePC server.
     * Encapsulates the common XML-RPC client logic for both server1 and server2.
     *
     * @param serverIp the ePC server IP address
     * @param psParas the parameters for the generic action
     * @return response string from ePC system, or error message prefixed with "99|"
     */
    private String executeGenericActionInternal(String serverIp, String psParas) {
        try {
            // Validate server IP
            if (serverIp == null || serverIp.isEmpty()) {
                return ERROR_PREFIX + "ePC XML-RPC server IP not configured";
            }

            // Build ePC server URL and create XML-RPC client
            String epcUrl = HTTP_PROTOCOL + serverIp + EPC_PORT + GEIM_ENDPOINT;
            XmlRpcClientConfigImpl config = new XmlRpcClientConfigImpl();
            config.setServerURL(new URL(epcUrl));

            XmlRpcClient client = new XmlRpcClient();
            client.setConfig(config);

            // Prepare parameters for XML-RPC call
            Vector<Object> params = new Vector<>();
            params.add(psParas);

            // Call remote method
            Object xmlRpcResult = client.execute(GEIM_METHOD, params);
            return (xmlRpcResult != null) ? xmlRpcResult.toString() : "";
        } catch (Exception ex) {
            _logger.debug("Error: [" + ex.getMessage() + "]");
            return ERROR_PREFIX + ex.getMessage();
        }
    }

    /**
     * Executes a generic action on the ePC server by calling the remote XML-RPC service.
     * Supports high availability by falling back to executeGenericAction2 (server2) if:
     * - Server1 throws an exception, OR
     * - Server1 returns a result where the first character is not "0"
     *
     * @param psParas the parameters for the generic action (typically pipe-delimited format)
     * @return response string from ePC system, or error message prefixed with "99|"
     * @throws ServiceException if service error occurs
     * @throws JsonProcessingException if JSON processing error occurs
     */
    @Override
    public String executeGenericAction(String psParas) throws ServiceException, JsonProcessingException {
        // Get ePC server1 IP from configuration
        String ePCReplyIP = TiConfig.getEpcXmlRpcServer1();
        String result = executeGenericActionInternal(ePCReplyIP, psParas);

        // Check if result indicates an error (first character not "0")
        if (result.length() > 0 && result.charAt(0) != SUCCESS_CODE) {
            // Server1 failed, try failover to server2
            return executeGenericAction2(psParas);
        }

        return result;
    }

    /**
     * Executes a generic action on the ePC server using the alternative (server2) endpoint.
     * Migrated from VB.NET executeGenericAction function.
     * Used as failover mechanism for high availability.
     *
     * @param psParas the parameters for the generic action (typically pipe-delimited format)
     * @return response string from ePC system, or error message prefixed with "99|"
     * @throws ServiceException if service error occurs
     * @throws JsonProcessingException if JSON processing error occurs
     */
    @Override
    public String executeGenericAction2(String psParas) throws ServiceException, JsonProcessingException {
        // Get ePC server2 IP from configuration
        String ePCReplyIP = TiConfig.getEpcXmlRpcServer2();
        return executeGenericActionInternal(ePCReplyIP, psParas);
    }
}
