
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
import de.znt.camstar.dto.base.CsSerializeable;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;


public abstract class TIMultiLotCarriersSetupRequestDto<T extends TIMultiLotCarriersSetupResponseDto>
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
    
	 		
    
    
    
    

	private CsParameter _selectionId = initChildParameter("SelectionId", true);
	
public String getSelectionId() 
{
    return _selectionId.getValue();
}
public CsParameter getSelectionIdCsElement() 
{
    return _selectionId;
}
public void setSelectionId(String value) 
{
   _selectionId.setValue(value);
}


    
    
    
	
	   
private BatchingCarrier _batchingCarrier = null;

public BatchingCarrier initBatchingCarrier() 
{
    if(_batchingCarrier == null)
    {
        _batchingCarrier = new BatchingCarrier(initChildNode("BatchingCarrier"));
    }
    return _batchingCarrier;
}
public void setBatchingCarrier(BatchingCarrier value) 
{
   _batchingCarrier=value;
}

	
	
public static class BatchingCarrier extends CsNode
{   
    public BatchingCarrier()
    {
        super("BatchingCarrier");
    }
    
    public BatchingCarrier(CsNode node)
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

    
	
	    
private Containers _containers = null;
public Containers initContainers() 
{
    if(_containers == null)
    {
        _containers = (Containers)addCsNodeList(new Containers());
    }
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

	
	    
private SingleLotCarriers _singleLotCarriers = null;
public SingleLotCarriers initSingleLotCarriers() 
{
    if(_singleLotCarriers == null)
    {
        _singleLotCarriers = (SingleLotCarriers)addCsNodeList(new SingleLotCarriers());
    }
    return _singleLotCarriers;
}

	
	
public static class SingleLotCarriers implements CsSerializeable
{
      private List<SingleLotCarriersItem> _singleLotCarriersItems = new ArrayList<SingleLotCarriersItem>();
    
      public Iterator<SingleLotCarriersItem> getSingleLotCarriersItems()
      {
          return _singleLotCarriersItems.iterator();
      }
        
      public SingleLotCarriersItem addSingleLotCarriersItem()
      {
         SingleLotCarriersItem item = new SingleLotCarriersItem();
         _singleLotCarriersItems.add(item);
         return item;
      }
      
    @Override
    public String getElementId()
    {
        return "SingleLotCarriers";
    }
    
    @Override
    public Element buildDom(Document xmlDoc, Element parentNode)
    {
        Element thisNode = xmlDoc.createElement(getElementId());
        parentNode.appendChild(thisNode);
        
        Iterator<SingleLotCarriersItem> listIterator = getSingleLotCarriersItems();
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
                addSingleLotCarriersItem().parseDom((Element)item);
            }
        }
    }
    
        
        
public static class SingleLotCarriersItem extends CsNode
{   

    public SingleLotCarriersItem()
    {
        
            super("__listItem");
        
        
        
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


    
    
    
    
	
	    
private Containers _containers = null;
public Containers initContainers() 
{
    if(_containers == null)
    {
        _containers = (Containers)addCsNodeList(new Containers());
    }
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


    
    
    
	
	   
private Level _level = (Level)addCsNode(new Level());

public Level getLevel() 
{
    return _level;
}
public void setLevel(Level value) 
{
   _level=value;
}

	
	
public static class Level extends CsNode
{   
    public Level()
    {
        super("__level");
    }
    
    public Level(CsNode node)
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
    

    public TIMultiLotCarriersSetupRequestDto() 
    {
        super("__service");
        setServiceType("TI_MultiLotCarriersSetup");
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
