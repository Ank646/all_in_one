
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


import java.util.*;
import org.w3c.dom.*;
import de.znt.camstar.dto.base.*;


public abstract class TIEquipmentThruputIncreaseRequestDto<T extends TIEquipmentThruputIncreaseResponseDto>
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
    
	 		
    
    
    
    

	private CsParameter _thruputAdjustQty = initChildParameter("ThruputAdjustQty", false);
	
public String getThruputAdjustQty() 
{
    return _thruputAdjustQty.getValue();
}
public CsParameter getThruputAdjustQtyCsElement() 
{
    return _thruputAdjustQty;
}
public void setThruputAdjustQty(String value) 
{
   _thruputAdjustQty.setValue(value);
}



	private CsParameter _thruputAdjustQty2 = initChildParameter("ThruputAdjustQty2", false);
	
public String getThruputAdjustQty2() 
{
    return _thruputAdjustQty2.getValue();
}
public CsParameter getThruputAdjustQty2CsElement() 
{
    return _thruputAdjustQty2;
}
public void setThruputAdjustQty2(String value) 
{
   _thruputAdjustQty2.setValue(value);
}


    
    
    
	
	   
private Equipment _equipment = (Equipment)addCsNode(new Equipment());

public Equipment getEquipment() 
{
    return _equipment;
}
public void setEquipment(Equipment value) 
{
   _equipment=value;
}

	
	
public static class Equipment extends CsNode
{   
    public Equipment()
    {
        super("Equipment");
    }
    
    public Equipment(CsNode node)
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
    	
    
 
      
    	
    	
    
    
    
	    
private Execute _execute = (Execute)addCsNode(new Execute());

public Execute getExecute() 
{
    return _execute;
}
public void setExecute(Execute value) 
{
   _execute=value;
}
    
	    
public static class Execute extends CsNode
{   
    public Execute()
    {
        super("__execute");
    }
    public Execute(CsNode node)
    {
        super(node);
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



	private CsParameter _aCEMessage = initChildParameter("ACEMessage", false);
	
public String getACEMessage() 
{
    return _aCEMessage.getValue();
}
public CsParameter getACEMessageCsElement() 
{
    return _aCEMessage;
}
public void setACEMessage(String value) 
{
   _aCEMessage.setValue(value);
}



	private CsParameter _aCEStatus = initChildParameter("ACEStatus", false);
	
public String getACEStatus() 
{
    return _aCEStatus.getValue();
}
public CsParameter getACEStatusCsElement() 
{
    return _aCEStatus;
}
public void setACEStatus(String value) 
{
   _aCEStatus.setValue(value);
}


    
    
    
    

}  
    

    public TIEquipmentThruputIncreaseRequestDto() 
    {
        super("__service");
        setServiceType("TI_EquipmentThruputIncrease");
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
