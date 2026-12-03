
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


public abstract class TI3WaybuyOffLabelTxnRequestDto<T extends TI3WaybuyOffLabelTxnResponseDto>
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
    
	 		
    
    
    
    

	private CsParameter _box2DLabel = initChildParameter("Box2DLabel", true);
	
public String getBox2DLabel() 
{
    return _box2DLabel.getValue();
}
public CsParameter getBox2DLabelCsElement() 
{
    return _box2DLabel;
}
public void setBox2DLabel(String value) 
{
   _box2DLabel.setValue(value);
}



	private CsParameter _boxChildLotSummary2DLabel = initChildParameter("BoxChildLotSummary2DLabel", true);
	
public String getBoxChildLotSummary2DLabel() 
{
    return _boxChildLotSummary2DLabel.getValue();
}
public CsParameter getBoxChildLotSummary2DLabelCsElement() 
{
    return _boxChildLotSummary2DLabel;
}
public void setBoxChildLotSummary2DLabel(String value) 
{
   _boxChildLotSummary2DLabel.setValue(value);
}



	private CsParameter _boxCustomer2DLabel = initChildParameter("BoxCustomer2DLabel", true);
	
public String getBoxCustomer2DLabel() 
{
    return _boxCustomer2DLabel.getValue();
}
public CsParameter getBoxCustomer2DLabelCsElement() 
{
    return _boxCustomer2DLabel;
}
public void setBoxCustomer2DLabel(String value) 
{
   _boxCustomer2DLabel.setValue(value);
}



	private CsParameter _boxQty = initChildParameter("BoxQty", false);
	
public String getBoxQty() 
{
    return _boxQty.getValue();
}
public CsParameter getBoxQtyCsElement() 
{
    return _boxQty;
}
public void setBoxQty(String value) 
{
   _boxQty.setValue(value);
}



	private CsParameter _boxSAPLPN = initChildParameter("BoxSAPLPN", false);
	
public String getBoxSAPLPN() 
{
    return _boxSAPLPN.getValue();
}
public CsParameter getBoxSAPLPNCsElement() 
{
    return _boxSAPLPN;
}
public void setBoxSAPLPN(String value) 
{
   _boxSAPLPN.setValue(value);
}



	private CsParameter _boxSMSLotId = initChildParameter("BoxSMSLotId", false);
	
public String getBoxSMSLotId() 
{
    return _boxSMSLotId.getValue();
}
public CsParameter getBoxSMSLotIdCsElement() 
{
    return _boxSMSLotId;
}
public void setBoxSMSLotId(String value) 
{
   _boxSMSLotId.setValue(value);
}



	private CsParameter _boxSTCWithID = initChildParameter("BoxSTCWithID", true);
	
public String getBoxSTCWithID() 
{
    return _boxSTCWithID.getValue();
}
public CsParameter getBoxSTCWithIDCsElement() 
{
    return _boxSTCWithID;
}
public void setBoxSTCWithID(String value) 
{
   _boxSTCWithID.setValue(value);
}



	private CsParameter _childSummaryBoxSTCWithID = initChildParameter("ChildSummaryBoxSTCWithID", true);
	
public String getChildSummaryBoxSTCWithID() 
{
    return _childSummaryBoxSTCWithID.getValue();
}
public CsParameter getChildSummaryBoxSTCWithIDCsElement() 
{
    return _childSummaryBoxSTCWithID;
}
public void setChildSummaryBoxSTCWithID(String value) 
{
   _childSummaryBoxSTCWithID.setValue(value);
}



	private CsParameter _customerBoxSTCWithID = initChildParameter("CustomerBoxSTCWithID", true);
	
public String getCustomerBoxSTCWithID() 
{
    return _customerBoxSTCWithID.getValue();
}
public CsParameter getCustomerBoxSTCWithIDCsElement() 
{
    return _customerBoxSTCWithID;
}
public void setCustomerBoxSTCWithID(String value) 
{
   _customerBoxSTCWithID.setValue(value);
}



	private CsParameter _lotInFormOf = initChildParameter("LotInFormOf", false);
	
public String getLotInFormOf() 
{
    return _lotInFormOf.getValue();
}
public CsParameter getLotInFormOfCsElement() 
{
    return _lotInFormOf;
}
public void setLotInFormOf(String value) 
{
   _lotInFormOf.setValue(value);
}



	private CsParameter _noofSet = initChildParameter("NoofSet", true);
	
public String getNoofSet() 
{
    return _noofSet.getValue();
}
public CsParameter getNoofSetCsElement() 
{
    return _noofSet;
}
public void setNoofSet(String value) 
{
   _noofSet.setValue(value);
}



	private CsParameter _packingOwner = initChildParameter("PackingOwner", false);
	
public String getPackingOwner() 
{
    return _packingOwner.getValue();
}
public CsParameter getPackingOwnerCsElement() 
{
    return _packingOwner;
}
public void setPackingOwner(String value) 
{
   _packingOwner.setValue(value);
}



	private CsParameter _reelPerBox = initChildParameter("ReelPerBox", false);
	
public String getReelPerBox() 
{
    return _reelPerBox.getValue();
}
public CsParameter getReelPerBoxCsElement() 
{
    return _reelPerBox;
}
public void setReelPerBox(String value) 
{
   _reelPerBox.setValue(value);
}



	private CsParameter _sMSLot = initChildParameter("SMSLot", false);
	
public String getSMSLot() 
{
    return _sMSLot.getValue();
}
public CsParameter getSMSLotCsElement() 
{
    return _sMSLot;
}
public void setSMSLot(String value) 
{
   _sMSLot.setValue(value);
}



	private CsParameter _tIPackLabelBuyOffState = initChildParameter("TI_PackLabelBuyOffState", true);
	
public String getTIPackLabelBuyOffState() 
{
    return _tIPackLabelBuyOffState.getValue();
}
public CsParameter getTIPackLabelBuyOffStateCsElement() 
{
    return _tIPackLabelBuyOffState;
}
public void setTIPackLabelBuyOffState(String value) 
{
   _tIPackLabelBuyOffState.setValue(value);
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

	
	   
private Employee _employee = (Employee)addCsNode(new Employee());

public Employee getEmployee() 
{
    return _employee;
}
public void setEmployee(Employee value) 
{
   _employee=value;
}

	
	
public static class Employee extends CsNode
{   
    public Employee()
    {
        super("Employee");
    }
    
    public Employee(CsNode node)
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

	
	   
private Factory _factory = (Factory)addCsNode(new Factory());

public Factory getFactory() 
{
    return _factory;
}
public void setFactory(Factory value) 
{
   _factory=value;
}

	
	
public static class Factory extends CsNode
{   
    public Factory()
    {
        super("Factory");
    }
    
    public Factory(CsNode node)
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

    
	
	    
private TI3WayPackLabelDetails _tI3WayPackLabelDetails = null;
public TI3WayPackLabelDetails initTI3WayPackLabelDetails() 
{
    if(_tI3WayPackLabelDetails == null)
    {
        _tI3WayPackLabelDetails = (TI3WayPackLabelDetails)addCsNodeList(new TI3WayPackLabelDetails());
    }
    return _tI3WayPackLabelDetails;
}

	
	
public static class TI3WayPackLabelDetails implements CsSerializeable
{
      private List<TI3WayPackLabelDetailsItem> _tI3WayPackLabelDetailsItems = new ArrayList<TI3WayPackLabelDetailsItem>();
    
      public Iterator<TI3WayPackLabelDetailsItem> getTI3WayPackLabelDetailsItems()
      {
          return _tI3WayPackLabelDetailsItems.iterator();
      }
        
      public TI3WayPackLabelDetailsItem addTI3WayPackLabelDetailsItem()
      {
         TI3WayPackLabelDetailsItem item = new TI3WayPackLabelDetailsItem();
         _tI3WayPackLabelDetailsItems.add(item);
         return item;
      }
      
    @Override
    public String getElementId()
    {
        return "TI_3WayPackLabelDetails";
    }
    
    @Override
    public Element buildDom(Document xmlDoc, Element parentNode)
    {
        Element thisNode = xmlDoc.createElement(getElementId());
        parentNode.appendChild(thisNode);
        
        Iterator<TI3WayPackLabelDetailsItem> listIterator = getTI3WayPackLabelDetailsItems();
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
                addTI3WayPackLabelDetailsItem().parseDom((Element)item);
            }
        }
    }
    
        
        
public static class TI3WayPackLabelDetailsItem extends CsNode
{   

    public TI3WayPackLabelDetailsItem()
    {
        
            super("__listItem");
        
        
        
    }
    
    
    
    
    

	private CsParameter _cHILDSUMMARY2DLABEL = initChildParameter("CHILDSUMMARY2DLABEL", true);
	
public String getCHILDSUMMARY2DLABEL() 
{
    return _cHILDSUMMARY2DLABEL.getValue();
}
public CsParameter getCHILDSUMMARY2DLABELCsElement() 
{
    return _cHILDSUMMARY2DLABEL;
}
public void setCHILDSUMMARY2DLABEL(String value) 
{
   _cHILDSUMMARY2DLABEL.setValue(value);
}



	private CsParameter _childSummarySTCWithID = initChildParameter("ChildSummarySTCWithID", true);
	
public String getChildSummarySTCWithID() 
{
    return _childSummarySTCWithID.getValue();
}
public CsParameter getChildSummarySTCWithIDCsElement() 
{
    return _childSummarySTCWithID;
}
public void setChildSummarySTCWithID(String value) 
{
   _childSummarySTCWithID.setValue(value);
}



	private CsParameter _cUSTOMER2DLABEL = initChildParameter("CUSTOMER2DLABEL", true);
	
public String getCUSTOMER2DLABEL() 
{
    return _cUSTOMER2DLABEL.getValue();
}
public CsParameter getCUSTOMER2DLABELCsElement() 
{
    return _cUSTOMER2DLABEL;
}
public void setCUSTOMER2DLABEL(String value) 
{
   _cUSTOMER2DLABEL.setValue(value);
}



	private CsParameter _customerSTCWithID = initChildParameter("CustomerSTCWithID", true);
	
public String getCustomerSTCWithID() 
{
    return _customerSTCWithID.getValue();
}
public CsParameter getCustomerSTCWithIDCsElement() 
{
    return _customerSTCWithID;
}
public void setCustomerSTCWithID(String value) 
{
   _customerSTCWithID.setValue(value);
}



	private CsParameter _mBB2DLabel = initChildParameter("MBB2DLabel", true);
	
public String getMBB2DLabel() 
{
    return _mBB2DLabel.getValue();
}
public CsParameter getMBB2DLabelCsElement() 
{
    return _mBB2DLabel;
}
public void setMBB2DLabel(String value) 
{
   _mBB2DLabel.setValue(value);
}



	private CsParameter _mBBChildLotSummary2DLabel = initChildParameter("MBBChildLotSummary2DLabel", true);
	
public String getMBBChildLotSummary2DLabel() 
{
    return _mBBChildLotSummary2DLabel.getValue();
}
public CsParameter getMBBChildLotSummary2DLabelCsElement() 
{
    return _mBBChildLotSummary2DLabel;
}
public void setMBBChildLotSummary2DLabel(String value) 
{
   _mBBChildLotSummary2DLabel.setValue(value);
}



	private CsParameter _mBBChildSummarySTCWithID = initChildParameter("MBBChildSummarySTCWithID", true);
	
public String getMBBChildSummarySTCWithID() 
{
    return _mBBChildSummarySTCWithID.getValue();
}
public CsParameter getMBBChildSummarySTCWithIDCsElement() 
{
    return _mBBChildSummarySTCWithID;
}
public void setMBBChildSummarySTCWithID(String value) 
{
   _mBBChildSummarySTCWithID.setValue(value);
}



	private CsParameter _mBBCustomer2DLabel = initChildParameter("MBBCustomer2DLabel", true);
	
public String getMBBCustomer2DLabel() 
{
    return _mBBCustomer2DLabel.getValue();
}
public CsParameter getMBBCustomer2DLabelCsElement() 
{
    return _mBBCustomer2DLabel;
}
public void setMBBCustomer2DLabel(String value) 
{
   _mBBCustomer2DLabel.setValue(value);
}



	private CsParameter _mBBCustomerSTCWithID = initChildParameter("MBBCustomerSTCWithID", true);
	
public String getMBBCustomerSTCWithID() 
{
    return _mBBCustomerSTCWithID.getValue();
}
public CsParameter getMBBCustomerSTCWithIDCsElement() 
{
    return _mBBCustomerSTCWithID;
}
public void setMBBCustomerSTCWithID(String value) 
{
   _mBBCustomerSTCWithID.setValue(value);
}



	private CsParameter _mBBQty = initChildParameter("MBBQty", true);
	
public String getMBBQty() 
{
    return _mBBQty.getValue();
}
public CsParameter getMBBQtyCsElement() 
{
    return _mBBQty;
}
public void setMBBQty(String value) 
{
   _mBBQty.setValue(value);
}



	private CsParameter _mBBSAPLPN = initChildParameter("MBBSAPLPN", true);
	
public String getMBBSAPLPN() 
{
    return _mBBSAPLPN.getValue();
}
public CsParameter getMBBSAPLPNCsElement() 
{
    return _mBBSAPLPN;
}
public void setMBBSAPLPN(String value) 
{
   _mBBSAPLPN.setValue(value);
}



	private CsParameter _mBBSMSLotID = initChildParameter("MBBSMSLotID", true);
	
public String getMBBSMSLotID() 
{
    return _mBBSMSLotID.getValue();
}
public CsParameter getMBBSMSLotIDCsElement() 
{
    return _mBBSMSLotID;
}
public void setMBBSMSLotID(String value) 
{
   _mBBSMSLotID.setValue(value);
}



	private CsParameter _mBBSTCWithID = initChildParameter("MBBSTCWithID", true);
	
public String getMBBSTCWithID() 
{
    return _mBBSTCWithID.getValue();
}
public CsParameter getMBBSTCWithIDCsElement() 
{
    return _mBBSTCWithID;
}
public void setMBBSTCWithID(String value) 
{
   _mBBSTCWithID.setValue(value);
}



	private CsParameter _eSDLOT = initChildParameter("ESDLOT", true);
	
public String getESDLOT() 
{
    return _eSDLOT.getValue();
}
public CsParameter getESDLOTCsElement() 
{
    return _eSDLOT;
}
public void setESDLOT(String value) 
{
   _eSDLOT.setValue(value);
}



	private CsParameter _railQty = initChildParameter("RailQty", true);
	
public String getRailQty() 
{
    return _railQty.getValue();
}
public CsParameter getRailQtyCsElement() 
{
    return _railQty;
}
public void setRailQty(String value) 
{
   _railQty.setValue(value);
}



	private CsParameter _sAPLPN = initChildParameter("SAPLPN", true);
	
public String getSAPLPN() 
{
    return _sAPLPN.getValue();
}
public CsParameter getSAPLPNCsElement() 
{
    return _sAPLPN;
}
public void setSAPLPN(String value) 
{
   _sAPLPN.setValue(value);
}



	private CsParameter _sMSLotID = initChildParameter("SMSLotID", true);
	
public String getSMSLotID() 
{
    return _sMSLotID.getValue();
}
public CsParameter getSMSLotIDCsElement() 
{
    return _sMSLotID;
}
public void setSMSLotID(String value) 
{
   _sMSLotID.setValue(value);
}



	private CsParameter _sTCWithID = initChildParameter("STCWithID", true);
	
public String getSTCWithID() 
{
    return _sTCWithID.getValue();
}
public CsParameter getSTCWithIDCsElement() 
{
    return _sTCWithID;
}
public void setSTCWithID(String value) 
{
   _sTCWithID.setValue(value);
}



	private CsParameter _tI2DLabel = initChildParameter("TI_2DLabel", true);
	
public String getTI2DLabel() 
{
    return _tI2DLabel.getValue();
}
public CsParameter getTI2DLabelCsElement() 
{
    return _tI2DLabel;
}
public void setTI2DLabel(String value) 
{
   _tI2DLabel.setValue(value);
}



	private CsParameter _tIPackLabelBuyOffState = initChildParameter("TI_PackLabelBuyOffState", true);
	
public String getTIPackLabelBuyOffState() 
{
    return _tIPackLabelBuyOffState.getValue();
}
public CsParameter getTIPackLabelBuyOffStateCsElement() 
{
    return _tIPackLabelBuyOffState;
}
public void setTIPackLabelBuyOffState(String value) 
{
   _tIPackLabelBuyOffState.setValue(value);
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
    

    public TI3WaybuyOffLabelTxnRequestDto() 
    {
        super("__service");
        setServiceType("TI_3WaybuyOffLabelTxn");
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
