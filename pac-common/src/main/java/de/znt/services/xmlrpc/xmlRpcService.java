package de.znt.services.xmlrpc;

import com.fasterxml.jackson.core.JsonProcessingException;
import de.znt.services.base.ServiceException;

/**
 * Interface for ePC XML-RPC remote service calls
 */
public interface xmlRpcService {

    /**
     * ePC Recipe XMLRPC - Inform ePC about recipe download
     *
     * @param psRecipe the recipe name/identifier
     * @param psEquip the equipment identifier
     * @param psReply the reply mechanism
     * @param psePCReplyIP the ePC reply IP address
     * @return response string from ePC system
     * @throws ServiceException if service error occurs
     * @throws JsonProcessingException if JSON processing error occurs
     */
    String informRecipeDownload(String psRecipe, String psEquip, String psReply, String psePCReplyIP)
            throws ServiceException, JsonProcessingException;

    /**
     * ePC XMLRPC - Execute generic action on ePC
     *
     * @param psParas the parameters for the generic action (typically JSON or XML formatted)
     * @return response string from ePC system
     * @throws ServiceException if service error occurs
     * @throws JsonProcessingException if JSON processing error occurs
     */
    String executeGenericAction(String psParas)
            throws ServiceException, JsonProcessingException;

    /**
     * ePC XMLRPC - Execute generic action on ePC (alternative method)
     *
     * @param psParas the parameters for the generic action (typically JSON or XML formatted)
     * @return response string from ePC system
     * @throws ServiceException if service error occurs
     * @throws JsonProcessingException if JSON processing error occurs
     */
    String executeGenericAction2(String psParas)
            throws ServiceException, JsonProcessingException;
}
