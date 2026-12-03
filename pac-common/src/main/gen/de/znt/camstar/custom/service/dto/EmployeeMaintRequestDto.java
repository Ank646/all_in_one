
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


import de.znt.camstar.dto.base.CsNode;
import de.znt.camstar.dto.base.CsParameter;
import de.znt.camstar.dto.base.CsRequest;
import org.w3c.dom.Document;
import org.w3c.dom.Element;


public abstract class EmployeeMaintRequestDto<T extends EmployeeMaintResponseDto>
    extends CsRequest<T>
{
    
    	
		    
private InputData _inputData = (InputData)addCsNode(new InputData());

public InputData getInputData() 
{
    return _inputData;
}
public void setInputData(InputData value) 
{
   _inputData=value;
}

		 	
public static class InputData extends CsNode
{   
    public InputData()
    {
        super("__inputData");
    }
    public InputData(CsNode node)
    {
        super(node);
    }
    
	 		
    
    
    
    
    
    
    
	
	   
private ObjectToChange _objectToChange = (ObjectToChange)addCsNode(new ObjectToChange());

public ObjectToChange getObjectToChange() 
{
    return _objectToChange;
}
public void setObjectToChange(ObjectToChange value) 
{
   _objectToChange=value;
}

	
	
public static class ObjectToChange extends CsNode
{   
    public ObjectToChange()
    {
        super("ObjectToChange");
    }
    
    public ObjectToChange(CsNode node)
    {
        super(node);
    }
    
    
	    
    
    
    

	private CsParameter _name = initChildParameter("__name", false);
	
public String getName() 
{
    return _name.getValue();
}
public CsParameter getNameCsElement() 
{
    return _name;
}
public void setName(String value) 
{
   _name.setValue(value);
}


    
    
    
    

    
}

    

}  
    	
    
 
      
    	
    	
		    
private Perform _perform = (Perform)addCsNode(new Perform());

public Perform getPerform() 
{
    return _perform;
}
public void setPerform(Perform value) 
{
   _perform=value;
}

    		
public static class Perform extends CsNode
{   
    public Perform()
    {
        super("__perform");
    }
    public Perform(CsNode node)
    {
        super(node);
    }
    
    		
    
    
    
    

	private CsParameter _eventName = initChildParameter("__eventName", false);
	
public String getEventName() 
{
    return _eventName.getValue();
}
public CsParameter getEventNameCsElement() 
{
    return _eventName;
}
public void setEventName(String value) 
{
   _eventName.setValue(value);
}


    
    
    
    

}    
    	
    
    
    

    
	    
private RequestData _requestData = (RequestData)addCsNode(new RequestData());

public RequestData getRequestData() 
{
    return _requestData;
}
public void setRequestData(RequestData value) 
{
   _requestData=value;
}

  	    
public static class RequestData extends CsNode
{   
    public RequestData()
    {
        super("__requestData");
    }
    public RequestData(CsNode node)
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


    
    
    
	
	   
private ObjectChanges _objectChanges = null;

public ObjectChanges initObjectChanges() 
{
    if(_objectChanges == null)
    {
        _objectChanges = new ObjectChanges(initChildNode("ObjectChanges"));
    }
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
    
    
	    
    
    
    

	private CsParameter _accessLevel = initChildParameter("AccessLevel", false);
	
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



	private CsParameter _fullName = initChildParameter("FullName", false);
	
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



	private CsParameter _emailAddress = initChildParameter("EmailAddress", false);
	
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
    

    public EmployeeMaintRequestDto() 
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
