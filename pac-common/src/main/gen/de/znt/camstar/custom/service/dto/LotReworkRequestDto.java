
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


public abstract class LotReworkRequestDto<T extends LotReworkResponseDto>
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
    
	 		
    
    

	private CsParameter _container = initNameChildParameter("Container", false);
	
public String getContainer() 
{
    return _container.getValue();
}
public CsParameter getContainerCsElement() 
{
    return _container;
}
public void setContainer(String value) 
{
   _container.setValue(value);
}



	private CsParameter _reworkReason = initNameChildParameter("ReworkReason", false);
	
public String getReworkReason() 
{
    return _reworkReason.getValue();
}
public CsParameter getReworkReasonCsElement() 
{
    return _reworkReason;
}
public void setReworkReason(String value) 
{
   _reworkReason.setValue(value);
}



	private CsParameter _toWorkflowStep = initNameChildParameter("ToWorkflowStep", false);
	
public String getToWorkflowStep() 
{
    return _toWorkflowStep.getValue();
}
public CsParameter getToWorkflowStepCsElement() 
{
    return _toWorkflowStep;
}
public void setToWorkflowStep(String value) 
{
   _toWorkflowStep.setValue(value);
}


    
    

	private CsParameter _cancelWIPTracking = initChildParameter("CancelWIPTracking", false);
	
public String getCancelWIPTracking() 
{
    return _cancelWIPTracking.getValue();
}
public CsParameter getCancelWIPTrackingCsElement() 
{
    return _cancelWIPTracking;
}
public void setCancelWIPTracking(String value) 
{
   _cancelWIPTracking.setValue(value);
}



	private CsParameter _toStepType = initChildParameter("ToStepType", false);
	
public String getToStepType() 
{
    return _toStepType.getValue();
}
public CsParameter getToStepTypeCsElement() 
{
    return _toStepType;
}
public void setToStepType(String value) 
{
   _toStepType.setValue(value);
}



	private CsParameter _splitBins = initChildParameter("SplitBins", true);
	
public String getSplitBins() 
{
    return _splitBins.getValue();
}
public CsParameter getSplitBinsCsElement() 
{
    return _splitBins;
}
public void setSplitBins(String value) 
{
   _splitBins.setValue(value);
}



	private CsParameter _triggerMoveIn = initChildParameter("TriggerMoveIn", true);
	
public String getTriggerMoveIn() 
{
    return _triggerMoveIn.getValue();
}
public CsParameter getTriggerMoveInCsElement() 
{
    return _triggerMoveIn;
}
public void setTriggerMoveIn(String value) 
{
   _triggerMoveIn.setValue(value);
}



	private CsParameter _yieldOffRejects = initChildParameter("YieldOffRejects", true);
	
public String getYieldOffRejects() 
{
    return _yieldOffRejects.getValue();
}
public CsParameter getYieldOffRejectsCsElement() 
{
    return _yieldOffRejects;
}
public void setYieldOffRejects(String value) 
{
   _yieldOffRejects.setValue(value);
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
    

    public LotReworkRequestDto() 
    {
        super("__service");
        setServiceType("LotRework");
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
