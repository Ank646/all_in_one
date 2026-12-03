
package de.znt.camstar.custom.service.dto;

/*
 * Copyright (c) 2020, by znt Zentren fuer Neue Technologien GmbH. 
 * All Rights Reserved.
 *
 * znt Zentren fuer Neue Technologien GmbH ("ZNT")
 * Lena-Christ-Str. 2
 * 82031 Gruenwald
 * GERMANY
 * +49 (89) 6418080
 *
 * This software is furnished under a license and may only be used,
 * copied, modified or distributed in accordance with the terms of such
 * license or as otherwise permitted by ZNT or an authorized third party.
 *
 * ZNT's warranty for the software and liability in connection with this
 * software are limited in accordance with the applicable license terms.
 */


import de.znt.camstar.dto.base.CsExceptionData;
import de.znt.camstar.dto.base.CsNode;
import de.znt.camstar.dto.base.CsParameter;
import de.znt.camstar.dto.base.CsResponse;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

public abstract class EmployeeMaintResponseDto 
    extends CsResponse
{
    
    	
private ResponseData _responseData = (ResponseData)addCsNode(new ResponseData());

public ResponseData getResponseData() 
{
    return _responseData;
}
public void setResponseData(ResponseData value) 
{
   _responseData=value;
}

  	    
public static class ResponseData extends CsNode
{   
    public ResponseData()
    {
        super("__responseData");
    }
    public ResponseData(CsNode node)
    {
        super(node);
    }
    
	    
    
    
    
    

	private CsParameter _completionMsg = initChildParameter("CompletionMsg", false);
	
public String getCompletionMsg() 
{
    return _completionMsg.getValue();
}
public CsParameter getCompletionMsgCsElement() 
{
    return _completionMsg;
}
public void setCompletionMsg(String value) 
{
   _completionMsg.setValue(value);
}


    
    
    
	
	   
private ObjectChanges _objectChanges = (ObjectChanges)addCsNode(new ObjectChanges());

public ObjectChanges getObjectChanges() 
{
    return _objectChanges;
}
public void setObjectChanges(ObjectChanges value) 
{
   _objectChanges=value;
}

	
	
public static class ObjectChanges extends CsNode
{   
    public ObjectChanges()
    {
        super("ObjectChanges");
    }
    
    public ObjectChanges(CsNode node)
    {
        super(node);
    }
    
    
	    
    
    
    

	private CsParameter _accessLevel = initChildParameter("AccessLevel", true);
	
public String getAccessLevel() 
{
    return _accessLevel.getValue();
}
public CsParameter getAccessLevelCsElement() 
{
    return _accessLevel;
}
public void setAccessLevel(String value) 
{
   _accessLevel.setValue(value);
}



	private CsParameter _fullName = initChildParameter("FullName", true);
	
public String getFullName() 
{
    return _fullName.getValue();
}
public CsParameter getFullNameCsElement() 
{
    return _fullName;
}
public void setFullName(String value) 
{
   _fullName.setValue(value);
}



	private CsParameter _emailAddress = initChildParameter("EmailAddress", true);
	
public String getEmailAddress() 
{
    return _emailAddress.getValue();
}
public CsParameter getEmailAddressCsElement() 
{
    return _emailAddress;
}
public void setEmailAddress(String value) 
{
   _emailAddress.setValue(value);
}


    
    
    
    

    
}

    

} 
	    
	    /**
		 * Sets the exception data 
		 * @param errorCode to set
		 * @param description to set
		 * @return CsExceptionData
		 */
		public final CsExceptionData setExceptionData(String errorCode, String description)
		{
		    CsExceptionData origExceptionData = getExceptionData();
			CsExceptionData exceptionData = setException(errorCode, description);
		    if (origExceptionData == null)
		    {
		        getResponseData().addCsNode(exceptionData);
		    }
		    return exceptionData;
		}
    

    public EmployeeMaintResponseDto() 
    {
        super("__service");
        setServiceType("EmployeeMaint");
    }
    

    protected void buildDom(Document xmlDoc)
    {
        Element xmlRoot = xmlDoc.getDocumentElement();
        buildDom(xmlDoc, xmlRoot);
    }

    protected void parseDom(Document xmlDoc)
    {
        Element xmlRoot = xmlDoc.getDocumentElement();
        parseDom(xmlRoot);
    }


}
