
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


public abstract class TILotWaferRingsSetupRequestDto<T extends TILotWaferRingsSetupResponseDto>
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
    
	 		
    
    
    
    

	private CsParameter _autoCreateWaferRings = initChildParameter("AutoCreateWaferRings", "False", false);
	
public String getAutoCreateWaferRings() 
{
    return _autoCreateWaferRings.getValue();
}
public CsParameter getAutoCreateWaferRingsCsElement() 
{
    return _autoCreateWaferRings;
}
public void setAutoCreateWaferRings(String value) 
{
   _autoCreateWaferRings.setValue(value);
}



	private CsParameter _disassociateAll = initChildParameter("DisassociateAll", "False", false);
	
public String getDisassociateAll() 
{
    return _disassociateAll.getValue();
}
public CsParameter getDisassociateAllCsElement() 
{
    return _disassociateAll;
}
public void setDisassociateAll(String value) 
{
   _disassociateAll.setValue(value);
}



	private CsParameter _selectionId = initChildParameter("SelectionId", false);
	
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


    
    
    
	
	   
private TICarrier _tICarrier = (TICarrier)addCsNode(new TICarrier());

public TICarrier getTICarrier() 
{
    return _tICarrier;
}
public void setTICarrier(TICarrier value) 
{
   _tICarrier=value;
}

	
	
public static class TICarrier extends CsNode
{   
    public TICarrier()
    {
        super("TI_Carrier");
    }
    
    public TICarrier(CsNode node)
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


    
    
    
    

}  
    

    public TILotWaferRingsSetupRequestDto() 
    {
        super("__service");
        setServiceType("TI_LotWaferRingsSetup");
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
