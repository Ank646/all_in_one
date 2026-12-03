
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


public abstract class CarrierAssignSlotMapRequestDto<T extends CarrierAssignSlotMapResponseDto>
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


    
    
    
	
	   
private Carrier _carrier = (Carrier)addCsNode(new Carrier());

public Carrier getCarrier() 
{
    return _carrier;
}
public void setCarrier(Carrier value) 
{
   _carrier=value;
}

	
	
public static class Carrier extends CsNode
{   
    public Carrier()
    {
        super("Carrier");
    }
    
    public Carrier(CsNode node)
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

    
	
	    
private Containers _containers = (Containers)addCsNodeList(new Containers());
public Containers getContainers() 
{
    return _containers;
}

	
	
public static class Containers implements CsSerializeable
{
      private List<ContainersItem> _containersItems = new ArrayList<ContainersItem>();
    
      public Iterator<ContainersItem> getContainersItems()
      {
          return _containersItems.iterator();
      }
        
      public ContainersItem addContainersItem()
      {
         ContainersItem item = new ContainersItem();
         _containersItems.add(item);
         return item;
      }
      
    @Override
    public String getElementId()
    {
        return "Containers";
    }
    
    @Override
    public Element buildDom(Document xmlDoc, Element parentNode)
    {
        Element thisNode = xmlDoc.createElement(getElementId());
        parentNode.appendChild(thisNode);
        
        Iterator<ContainersItem> listIterator = getContainersItems();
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
                addContainersItem().parseDom((Element)item);
            }
        }
    }
    
        
        
public static class ContainersItem extends CsNode
{   

    public ContainersItem()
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

	
	    
private Details _details = (Details)addCsNodeList(new Details());
public Details getDetails() 
{
    return _details;
}

	
	
public static class Details implements CsSerializeable
{
      private List<DetailsItem> _detailsItems = new ArrayList<DetailsItem>();
    
      public Iterator<DetailsItem> getDetailsItems()
      {
          return _detailsItems.iterator();
      }
        
      public DetailsItem addDetailsItem()
      {
         DetailsItem item = new DetailsItem();
         _detailsItems.add(item);
         return item;
      }
      
    @Override
    public String getElementId()
    {
        return "Details";
    }
    
    @Override
    public Element buildDom(Document xmlDoc, Element parentNode)
    {
        Element thisNode = xmlDoc.createElement(getElementId());
        parentNode.appendChild(thisNode);
        
        Iterator<DetailsItem> listIterator = getDetailsItems();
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
                addDetailsItem().parseDom((Element)item);
            }
        }
    }
    
        
        
public static class DetailsItem extends CsNode
{   

    public DetailsItem()
    {
        
            super("__listItem");
        
        
        
    }
    
    
    
    
    

	private CsParameter _slotNumber = initChildParameter("SlotNumber", false);
	
public String getSlotNumber() 
{
    return _slotNumber.getValue();
}
public CsParameter getSlotNumberCsElement() 
{
    return _slotNumber;
}
public void setSlotNumber(String value) 
{
   _slotNumber.setValue(value);
}



	private CsParameter _status = initChildParameter("Status", false);
	
public String getStatus() 
{
    return _status.getValue();
}
public CsParameter getStatusCsElement() 
{
    return _status;
}
public void setStatus(String value) 
{
   _status.setValue(value);
}



	private CsParameter _waferNumber = initChildParameter("WaferNumber", false);
	
public String getWaferNumber() 
{
    return _waferNumber.getValue();
}
public CsParameter getWaferNumberCsElement() 
{
    return _waferNumber;
}
public void setWaferNumber(String value) 
{
   _waferNumber.setValue(value);
}



	private CsParameter _waferScribeNumber = initChildParameter("WaferScribeNumber", false);
	
public String getWaferScribeNumber() 
{
    return _waferScribeNumber.getValue();
}
public CsParameter getWaferScribeNumberCsElement() 
{
    return _waferScribeNumber;
}
public void setWaferScribeNumber(String value) 
{
   _waferScribeNumber.setValue(value);
}


    
    
    
	
	   
private Lot _lot = null;

public Lot initLot() 
{
    if(_lot == null)
    {
        _lot = new Lot(initChildNode("Lot"));
    }
    return _lot;
}
public void setLot(Lot value) 
{
   _lot=value;
}

	
	
public static class Lot extends CsNode
{   
    public Lot()
    {
        super("Lot");
    }
    
    public Lot(CsNode node)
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
    

    public CarrierAssignSlotMapRequestDto() 
    {
        super("__service");
        setServiceType("CarrierAssignSlotMap");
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
