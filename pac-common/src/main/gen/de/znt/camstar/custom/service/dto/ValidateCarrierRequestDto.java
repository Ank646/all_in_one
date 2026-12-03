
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


public abstract class ValidateCarrierRequestDto<T extends ValidateCarrierResponseDto>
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
    
	 		
    
    
    
    

	private CsParameter _computerName = initChildParameter("ComputerName", false);
	
public String getComputerName() 
{
    return _computerName.getValue();
}
public CsParameter getComputerNameCsElement() 
{
    return _computerName;
}
public void setComputerName(String value) 
{
   _computerName.setValue(value);
}



	private CsParameter _wIPMainTxn = initChildParameter("WIPMainTxn", false);
	
public String getWIPMainTxn() 
{
    return _wIPMainTxn.getValue();
}
public CsParameter getWIPMainTxnCsElement() 
{
    return _wIPMainTxn;
}
public void setWIPMainTxn(String value) 
{
   _wIPMainTxn.setValue(value);
}


    
    
    
	
	   
private Container _container = (Container)addCsNode(new Container());

public Container getContainer() 
{
    return _container;
}
public void setContainer(Container value) 
{
   _container=value;
}

	
	
public static class Container extends CsNode
{   
    public Container()
    {
        super("Container");
    }
    
    public Container(CsNode node)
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

    
	
	    
private CarriersToValidate _carriersToValidate = (CarriersToValidate)addCsNodeList(new CarriersToValidate());
public CarriersToValidate getCarriersToValidate() 
{
    return _carriersToValidate;
}

	
	
public static class CarriersToValidate implements CsSerializeable
{
      private List<CarriersToValidateItem> _carriersToValidateItems = new ArrayList<CarriersToValidateItem>();
    
      public Iterator<CarriersToValidateItem> getCarriersToValidateItems()
      {
          return _carriersToValidateItems.iterator();
      }
        
      public CarriersToValidateItem addCarriersToValidateItem()
      {
         CarriersToValidateItem item = new CarriersToValidateItem();
         _carriersToValidateItems.add(item);
         return item;
      }
      
    @Override
    public String getElementId()
    {
        return "CarriersToValidate";
    }
    
    @Override
    public Element buildDom(Document xmlDoc, Element parentNode)
    {
        Element thisNode = xmlDoc.createElement(getElementId());
        parentNode.appendChild(thisNode);
        
        Iterator<CarriersToValidateItem> listIterator = getCarriersToValidateItems();
        while(listIterator.hasNext())
        {
            listIterator.next().buildDom(xmlDoc, thisNode);
        }
        return thisNode;
    }
    
    @Override
    public void parseDom(Element parentNode)
    {
        NodeList childNodes = parentNode.getChildNodes();
        int length = childNodes.getLength();
        for (int index = 0; index < length; index++)
        {
            Node item = childNodes.item(index);
            if (item instanceof Element)
            {
                addCarriersToValidateItem().parseDom((Element)item);
            }
        }
    }
    
        
        
public static class CarriersToValidateItem extends CsNode
{   

    public CarriersToValidateItem()
    {
        
            super("__listItem");
        
        
        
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

	
	    
private TIWaferRingsToValidate _tIWaferRingsToValidate = (TIWaferRingsToValidate)addCsNodeList(new TIWaferRingsToValidate());
public TIWaferRingsToValidate getTIWaferRingsToValidate() 
{
    return _tIWaferRingsToValidate;
}

	
	
public static class TIWaferRingsToValidate implements CsSerializeable
{
      private List<TIWaferRingsToValidateItem> _tIWaferRingsToValidateItems = new ArrayList<TIWaferRingsToValidateItem>();
    
      public Iterator<TIWaferRingsToValidateItem> getTIWaferRingsToValidateItems()
      {
          return _tIWaferRingsToValidateItems.iterator();
      }
        
      public TIWaferRingsToValidateItem addTIWaferRingsToValidateItem()
      {
         TIWaferRingsToValidateItem item = new TIWaferRingsToValidateItem();
         _tIWaferRingsToValidateItems.add(item);
         return item;
      }
      
    @Override
    public String getElementId()
    {
        return "TI_WaferRingsToValidate";
    }
    
    @Override
    public Element buildDom(Document xmlDoc, Element parentNode)
    {
        Element thisNode = xmlDoc.createElement(getElementId());
        parentNode.appendChild(thisNode);
        
        Iterator<TIWaferRingsToValidateItem> listIterator = getTIWaferRingsToValidateItems();
        while(listIterator.hasNext())
        {
            listIterator.next().buildDom(xmlDoc, thisNode);
        }
        return thisNode;
    }
    
    @Override
    public void parseDom(Element parentNode)
    {
        NodeList childNodes = parentNode.getChildNodes();
        int length = childNodes.getLength();
        for (int index = 0; index < length; index++)
        {
            Node item = childNodes.item(index);
            if (item instanceof Element)
            {
                addTIWaferRingsToValidateItem().parseDom((Element)item);
            }
        }
    }
    
        
        
public static class TIWaferRingsToValidateItem extends CsNode
{   

    public TIWaferRingsToValidateItem()
    {
        
            super("__listItem");
        
        
        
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
    

    public ValidateCarrierRequestDto() 
    {
        super("__service");
        setServiceType("ValidateCarrier");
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
