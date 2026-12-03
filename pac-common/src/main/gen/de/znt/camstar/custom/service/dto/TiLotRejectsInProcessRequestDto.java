/*
 * Copyright (c) 2024, by znt Zentren fuer Neue Technologien GmbH.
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

package de.znt.camstar.custom.service.dto;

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

public class TiLotRejectsInProcessRequestDto<T extends TiLotRejectsInProcessResponseDto>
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

        private CsParameter _equipment = initNameChildParameter("Equipment", false);

        public String getEquipment()
        {
            return _equipment.getValue();
        }
        public CsParameter getEquipmentCsElement()
        {
            return _equipment;
        }
        public void setEquipment(String value)
        {
            _equipment.setValue(value);
        }

        private ProcessType _processType = (ProcessType)addCsNode(new ProcessType());

        public ProcessType getProcessType()
        {
            return _processType;
        }
        public void setProcessType(ProcessType value)
        {
            _processType=value;
        }



        public static class ProcessType extends CsNode
        {
            public ProcessType()
            {
                super("ProcessType");
            }

            public ProcessType(CsNode node)
            {
                super(node);
            }







            private CsParameter _name = initChildParameter("__name", "NORMAL", false);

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




                private CsParameter _lossReason = initNameChildParameter("LossReason", false);

                public String getLossReason()
                {
                    return _lossReason.getValue();
                }
                public CsParameter getLossReasonCsElement()
                {
                    return _lossReason;
                }
                public void setLossReason(String value)
                {
                    _lossReason.setValue(value);
                }



                private CsParameter _rejectCategory = initNameChildParameter("RejectCategory", false);

                public String getRejectCategory()
                {
                    return _rejectCategory.getValue();
                }
                public CsParameter getRejectCategoryCsElement()
                {
                    return _rejectCategory;
                }
                public void setRejectCategory(String value)
                {
                    _rejectCategory.setValue(value);
                }





                private CsParameter _bonusBackRejectQty = initChildParameter("BonusBackRejectQty", false);

                public String getBonusBackRejectQty()
                {
                    return _bonusBackRejectQty.getValue();
                }
                public CsParameter getBonusBackRejectQtyCsElement()
                {
                    return _bonusBackRejectQty;
                }
                public void setBonusBackRejectQty(String value)
                {
                    _bonusBackRejectQty.setValue(value);
                }



                private CsParameter _defectQty = initChildParameter("DefectQty", false);

                public String getDefectQty()
                {
                    return _defectQty.getValue();
                }
                public CsParameter getDefectQtyCsElement()
                {
                    return _defectQty;
                }
                public void setDefectQty(String value)
                {
                    _defectQty.setValue(value);
                }



                private CsParameter _invalidRejectQty = initChildParameter("InvalidRejectQty", false);

                public String getInvalidRejectQty()
                {
                    return _invalidRejectQty.getValue();
                }
                public CsParameter getInvalidRejectQtyCsElement()
                {
                    return _invalidRejectQty;
                }
                public void setInvalidRejectQty(String value)
                {
                    _invalidRejectQty.setValue(value);
                }



                private CsParameter _rejectCause = initChildParameter("RejectCause", false);

                public String getRejectCause()
                {
                    return _rejectCause.getValue();
                }
                public CsParameter getRejectCauseCsElement()
                {
                    return _rejectCause;
                }
                public void setRejectCause(String value)
                {
                    _rejectCause.setValue(value);
                }



                private CsParameter _rejectComment = initChildParameter("RejectComment", false);

                public String getRejectComment()
                {
                    return _rejectComment.getValue();
                }
                public CsParameter getRejectCommentCsElement()
                {
                    return _rejectComment;
                }
                public void setRejectComment(String value)
                {
                    _rejectComment.setValue(value);
                }

                private CsParameter _rejectQty = initChildParameter("RejectQty", false);

                public String getRejectQty()
                {
                    return _rejectQty.getValue();
                }
                public CsParameter getRejectQtyCsElement()
                {
                    return _rejectQty;
                }
                public void setRejectQty(String value)
                {
                    _rejectQty.setValue(value);
                }

                private CsParameter _reworkableRejectQty = initChildParameter("ReworkableRejectQty", false);

                public String getReworkableRejectQty()
                {
                    return _reworkableRejectQty.getValue();
                }
                public CsParameter getReworkableRejectQtyCsElement()
                {
                    return _reworkableRejectQty;
                }
                public void setReworkableRejectQty(String value)
                {
                    _reworkableRejectQty.setValue(value);
                }

                private CsParameter _unidentifiableRejectQty = initChildParameter("UnidentifiableRejectQty", false);

                public String getUnidentifiableRejectQty()
                {
                    return _unidentifiableRejectQty.getValue();
                }
                public CsParameter getUnidentifiableRejectQtyCsElement()
                {
                    return _unidentifiableRejectQty;
                }
                public void setUnidentifiableRejectQty(String value)
                {
                    _unidentifiableRejectQty.setValue(value);
                }

                private CsParameter _validRejectQty = initChildParameter("ValidRejectQty", false);

                public String getValidRejectQty()
                {
                    return _validRejectQty.getValue();
                }
                public CsParameter getValidRejectQtyCsElement()
                {
                    return _validRejectQty;
                }
                public void setValidRejectQty(String value)
                {
                    _validRejectQty.setValue(value);
                }

                private CsParameter _waferRejectsQty = initChildParameter("WaferRejectsQty", false);

                public String getWaferRejectsQty()
                {
                    return _waferRejectsQty.getValue();
                }
                public CsParameter getWaferRejectsQtyCsElement()
                {
                    return _waferRejectsQty;
                }
                public void setWaferRejectsQty(String value)
                {
                    _waferRejectsQty.setValue(value);
                }

                private CsParameter _waferRejectsType = initChildParameter("WaferRejectsType", false);

                public String getWaferRejectsType()
                {
                    return _waferRejectsType.getValue();
                }
                public CsParameter getWaferRejectsTypeCsElement()
                {
                    return _waferRejectsType;
                }
                public void setWaferRejectsType(String value)
                {
                    _waferRejectsType.setValue(value);
                }

                private CsParameter _waferRejectsXLocation = initChildParameter("WaferRejectsXLocation", false);

                public String getWaferRejectsXLocation()
                {
                    return _waferRejectsXLocation.getValue();
                }
                public CsParameter getWaferRejectsXLocationCsElement()
                {
                    return _waferRejectsXLocation;
                }
                public void setWaferRejectsXLocation(String value)
                {
                    _waferRejectsXLocation.setValue(value);
                }

                private CsParameter _waferRejectsYLocation = initChildParameter("WaferRejectsYLocation", false);

                public String getWaferRejectsYLocation()
                {
                    return _waferRejectsYLocation.getValue();
                }
                public CsParameter getWaferRejectsYLocationCsElement()
                {
                    return _waferRejectsYLocation;
                }
                public void setWaferRejectsYLocation(String value)
                {
                    _waferRejectsYLocation.setValue(value);
                }

                private CsParameter _waferRejectsZLocation = initChildParameter("WaferRejectsZLocation", false);

                public String getWaferRejectsZLocation()
                {
                    return _waferRejectsZLocation.getValue();
                }
                public CsParameter getWaferRejectsZLocationCsElement()
                {
                    return _waferRejectsZLocation;
                }
                public void setWaferRejectsZLocation(String value)
                {
                    _waferRejectsZLocation.setValue(value);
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

                private CsParameter _yieldOffWafer = initChildParameter("YieldOffWafer", false);

                public String getYieldOffWafer()
                {
                    return _yieldOffWafer.getValue();
                }
                public CsParameter getYieldOffWaferCsElement()
                {
                    return _yieldOffWafer;
                }
                public void setYieldOffWafer(String value)
                {
                    _yieldOffWafer.setValue(value);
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

        private CsParameter _allowDefectQty = initChildParameter("AllowDefectQty", false);

        public String getAllowDefectQty()
        {
            return _allowDefectQty.getValue();
        }
        public CsParameter getAllowDefectQtyCsElement()
        {
            return _allowDefectQty;
        }
        public void setAllowDefectQty(String value)
        {
            _allowDefectQty.setValue(value);
        }

        private CsParameter _allowReworkableRejectQty = initChildParameter("AllowReworkableRejectQty", false);

        public String getAllowReworkableRejectQty()
        {
            return _allowReworkableRejectQty.getValue();
        }
        public CsParameter getAllowReworkableRejectQtyCsElement()
        {
            return _allowReworkableRejectQty;
        }
        public void setAllowReworkableRejectQty(String value)
        {
            _allowReworkableRejectQty.setValue(value);
        }

        private CsParameter _allowUnidentifiableRejectQty = initChildParameter("AllowUnidentifiableRejectQty", false);

        public String getAllowUnidentifiableRejectQty()
        {
            return _allowUnidentifiableRejectQty.getValue();
        }
        public CsParameter getAllowUnidentifiableRejectQtyCsElement()
        {
            return _allowUnidentifiableRejectQty;
        }
        public void setAllowUnidentifiableRejectQty(String value)
        {
            _allowUnidentifiableRejectQty.setValue(value);
        }

        private CsParameter _isWaferProcessing = initChildParameter("IsWaferProcessing", false);

        public String getIsWaferProcessing()
        {
            return _isWaferProcessing.getValue();
        }
        public CsParameter getIsWaferProcessingCsElement()
        {
            return _isWaferProcessing;
        }
        public void setIsWaferProcessing(String value)
        {
            _isWaferProcessing.setValue(value);
        }

        private CsParameter _maxRejectQty = initChildParameter("MaxRejectQty", false);

        public String getMaxRejectQty()
        {
            return _maxRejectQty.getValue();
        }
        public CsParameter getMaxRejectQtyCsElement()
        {
            return _maxRejectQty;
        }
        public void setMaxRejectQty(String value)
        {
            _maxRejectQty.setValue(value);
        }

        private CsParameter _maxInProcessQty = initChildParameter("MaxInProcessQty", false);

        public String getMaxInProcessQty()
        {
            return _maxInProcessQty.getValue();
        }
        public CsParameter getMaxInProcessQtyCsElement()
        {
            return _maxInProcessQty;
        }
        public void setMaxInProcessQty(String value)
        {
            _maxInProcessQty.setValue(value);
        }

        private CsParameter _maxProcessedQty = initChildParameter("MaxProcessedQty", false);

        public String getMaxProcessedQty()
        {
            return _maxProcessedQty.getValue();
        }
        public CsParameter getMaxProcessedQtyCsElement()
        {
            return _maxProcessedQty;
        }
        public void setMaxProcessedQty(String value)
        {
            _maxProcessedQty.setValue(value);
        }

        private CsParameter _maxQtyToProcess = initChildParameter("MaxQtyToProcess", false);

        public String getMaxQtyToProcess()
        {
            return _maxQtyToProcess.getValue();
        }
        public CsParameter getMaxQtyToProcessCsElement()
        {
            return _maxQtyToProcess;
        }
        public void setMaxQtyToProcess(String value)
        {
            _maxQtyToProcess.setValue(value);
        }

        private CsParameter _maxStandbyQty = initChildParameter("MaxStandbyQty", false);

        public String getMaxStandbyQty()
        {
            return _maxStandbyQty.getValue();
        }
        public CsParameter getMaxStandbyQtyCsElement()
        {
            return _maxStandbyQty;
        }
        public void setMaxStandbyQty(String value)
        {
            _maxStandbyQty.setValue(value);
        }

        private CurrentDetails _currentDetails = (CurrentDetails)addCsNode(new CurrentDetails());

        public CurrentDetails getCurrentDetails()
        {
            return _currentDetails;
        }
        public void setCurrentDetails(CurrentDetails value)
        {
            _currentDetails=value;
        }

        public static class CurrentDetails extends CsNode
        {
            public CurrentDetails()
            {
                super("CurrentDetails");
            }

            public CurrentDetails(CsNode node)
            {
                super(node);
            }

            private CsParameter _bonusBackRejectQty = initChildParameter("BonusBackRejectQty", false);

            public String getBonusBackRejectQty()
            {
                return _bonusBackRejectQty.getValue();
            }
            public CsParameter getBonusBackRejectQtyCsElement()
            {
                return _bonusBackRejectQty;
            }
            public void setBonusBackRejectQty(String value)
            {
                _bonusBackRejectQty.setValue(value);
            }

            private CsParameter _defectQty = initChildParameter("DefectQty", false);

            public String getDefectQty()
            {
                return _defectQty.getValue();
            }
            public CsParameter getDefectQtyCsElement()
            {
                return _defectQty;
            }
            public void setDefectQty(String value)
            {
                _defectQty.setValue(value);
            }

            private CsParameter _invalidRejectQty = initChildParameter("InvalidRejectQty", false);

            public String getInvalidRejectQty()
            {
                return _invalidRejectQty.getValue();
            }
            public CsParameter getInvalidRejectQtyCsElement()
            {
                return _invalidRejectQty;
            }
            public void setInvalidRejectQty(String value)
            {
                _invalidRejectQty.setValue(value);
            }

            private CsParameter _lossReason = initChildParameter("LossReason", false);

            public String getLossReason()
            {
                return _lossReason.getValue();
            }
            public CsParameter getLossReasonCsElement()
            {
                return _lossReason;
            }
            public void setLossReason(String value)
            {
                _lossReason.setValue(value);
            }

            private CsParameter _lossReasonDescription = initChildParameter("LossReasonDescription", false);

            public String getLossReasonDescription()
            {
                return _lossReasonDescription.getValue();
            }
            public CsParameter getLossReasonDescriptionCsElement()
            {
                return _lossReasonDescription;
            }
            public void setLossReasonDescription(String value)
            {
                _lossReasonDescription.setValue(value);
            }

            private CsParameter _rejectCategory = initChildParameter("RejectCategory", false);

            public String getRejectCategory()
            {
                return _rejectCategory.getValue();
            }
            public CsParameter getRejectCategoryCsElement()
            {
                return _rejectCategory;
            }
            public void setRejectCategory(String value)
            {
                _rejectCategory.setValue(value);
            }

            private CsParameter _rejectCause = initChildParameter("RejectCause", false);

            public String getRejectCause()
            {
                return _rejectCause.getValue();
            }
            public CsParameter getRejectCauseCsElement()
            {
                return _rejectCause;
            }
            public void setRejectCause(String value)
            {
                _rejectCause.setValue(value);
            }

            private CsParameter _rejectComment = initChildParameter("RejectComment", false);

            public String getRejectComment()
            {
                return _rejectComment.getValue();
            }
            public CsParameter getRejectCommentCsElement()
            {
                return _rejectComment;
            }
            public void setRejectComment(String value)
            {
                _rejectComment.setValue(value);
            }

            private CsParameter _rejectQty = initChildParameter("RejectQty", false);

            public String getRejectQty()
            {
                return _rejectQty.getValue();
            }
            public CsParameter getRejectQtyCsElement()
            {
                return _rejectQty;
            }
            public void setRejectQty(String value)
            {
                _rejectQty.setValue(value);
            }

            private CsParameter _rejectWholeSubProduct = initChildParameter("RejectWholeSubProduct", false);

            public String getRejectWholeSubProduct()
            {
                return _rejectWholeSubProduct.getValue();
            }
            public CsParameter getRejectWholeSubProductCsElement()
            {
                return _rejectWholeSubProduct;
            }
            public void setRejectWholeSubProduct(String value)
            {
                _rejectWholeSubProduct.setValue(value);
            }

            private CsParameter _reworkableRejectQty = initChildParameter("ReworkableRejectQty", false);

            public String getReworkableRejectQty()
            {
                return _reworkableRejectQty.getValue();
            }
            public CsParameter getReworkableRejectQtyCsElement()
            {
                return _reworkableRejectQty;
            }
            public void setReworkableRejectQty(String value)
            {
                _reworkableRejectQty.setValue(value);
            }

            private CsParameter _unidentifiableRejectQty = initChildParameter("UnidentifiableRejectQty", false);

            public String getUnidentifiableRejectQty()
            {
                return _unidentifiableRejectQty.getValue();
            }
            public CsParameter getUnidentifiableRejectQtyCsElement()
            {
                return _unidentifiableRejectQty;
            }
            public void setUnidentifiableRejectQty(String value)
            {
                _unidentifiableRejectQty.setValue(value);
            }

            private CsParameter _validRejectQty = initChildParameter("ValidRejectQty", false);

            public String getValidRejectQty()
            {
                return _validRejectQty.getValue();
            }
            public CsParameter getValidRejectQtyCsElement()
            {
                return _validRejectQty;
            }
            public void setValidRejectQty(String value)
            {
                _validRejectQty.setValue(value);
            }

            private CsParameter _waferRejectsQty = initChildParameter("WaferRejectsQty", false);

            public String getWaferRejectsQty()
            {
                return _waferRejectsQty.getValue();
            }
            public CsParameter getWaferRejectsQtyCsElement()
            {
                return _waferRejectsQty;
            }
            public void setWaferRejectsQty(String value)
            {
                _waferRejectsQty.setValue(value);
            }

            private CsParameter _waferRejectsType = initChildParameter("WaferRejectsType", false);

            public String getWaferRejectsType()
            {
                return _waferRejectsType.getValue();
            }
            public CsParameter getWaferRejectsTypeCsElement()
            {
                return _waferRejectsType;
            }
            public void setWaferRejectsType(String value)
            {
                _waferRejectsType.setValue(value);
            }

            private CsParameter _waferRejectsXLocation = initChildParameter("WaferRejectsXLocation", false);

            public String getWaferRejectsXLocation()
            {
                return _waferRejectsXLocation.getValue();
            }
            public CsParameter getWaferRejectsXLocationCsElement()
            {
                return _waferRejectsXLocation;
            }
            public void setWaferRejectsXLocation(String value)
            {
                _waferRejectsXLocation.setValue(value);
            }

            private CsParameter _waferRejectsYLocation = initChildParameter("WaferRejectsYLocation", false);

            public String getWaferRejectsYLocation()
            {
                return _waferRejectsYLocation.getValue();
            }
            public CsParameter getWaferRejectsYLocationCsElement()
            {
                return _waferRejectsYLocation;
            }
            public void setWaferRejectsYLocation(String value)
            {
                _waferRejectsYLocation.setValue(value);
            }

            private CsParameter _waferRejectsZLocation = initChildParameter("WaferRejectsZLocation", false);

            public String getWaferRejectsZLocation()
            {
                return _waferRejectsZLocation.getValue();
            }
            public CsParameter getWaferRejectsZLocationCsElement()
            {
                return _waferRejectsZLocation;
            }
            public void setWaferRejectsZLocation(String value)
            {
                _waferRejectsZLocation.setValue(value);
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

            private CsParameter _yieldOffWafer = initChildParameter("YieldOffWafer", false);

            public String getYieldOffWafer()
            {
                return _yieldOffWafer.getValue();
            }
            public CsParameter getYieldOffWaferCsElement()
            {
                return _yieldOffWafer;
            }
            public void setYieldOffWafer(String value)
            {
                _yieldOffWafer.setValue(value);
            }
        }

        private LossReason _lossReason = (LossReason)addCsNode(new LossReason());

        public LossReason getLossReason()
        {
            return _lossReason;
        }
        public void setLossReason(LossReason value)
        {
            _lossReason=value;
        }

        public static class LossReason extends CsNode
        {
            public LossReason()
            {
                super("LossReason");
            }

            public LossReason(CsNode node)
            {
                super(node);
            }

            private RequestSelectionValuesEx _requestSelectionValuesEx = (RequestSelectionValuesEx)addCsNode(new RequestSelectionValuesEx());

            public RequestSelectionValuesEx getRequestSelectionValuesEx()
            {
                return _requestSelectionValuesEx;
            }
            public void setRequestSelectionValuesEx(RequestSelectionValuesEx value)
            {
                _requestSelectionValuesEx=value;
            }

            public static class RequestSelectionValuesEx extends CsNode
            {
                public RequestSelectionValuesEx()
                {
                    super("__requestSelectionValuesEx");
                }

                public RequestSelectionValuesEx(CsNode node)
                {
                    super(node);
                }

                private QueryParameters _queryParameters = (QueryParameters)addCsNodeList(new QueryParameters());
                public QueryParameters getQueryParameters()
                {
                    return _queryParameters;
                }

                public static class QueryParameters implements CsSerializeable
                {
                    private List<QueryParametersItem> _queryParametersItems = new ArrayList<QueryParametersItem>();

                    public Iterator<QueryParametersItem> getQueryParametersItems()
                    {
                        return _queryParametersItems.iterator();
                    }

                    public QueryParametersItem addQueryParametersItem()
                    {
                        QueryParametersItem item = new QueryParametersItem();
                        _queryParametersItems.add(item);
                        return item;
                    }

                    @Override
                    public String getElementId()
                    {
                        return "__queryParameters";
                    }

                    @Override
                    public Element buildDom(Document xmlDoc, Element parentNode)
                    {
                        Element thisNode = xmlDoc.createElement(getElementId());
                        parentNode.appendChild(thisNode);

                        Iterator<QueryParametersItem> listIterator = getQueryParametersItems();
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
                                addQueryParametersItem().parseDom((Element)item);
                            }
                        }
                    }

                    public static class QueryParametersItem extends CsNode
                    {

                        public QueryParametersItem()
                        {
                            super("__parameter");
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

                        private CsParameter _value = initChildParameter("__value", false);

                        public String getValue()
                        {
                            return _value.getValue();
                        }
                        public CsParameter getValueCsElement()
                        {
                            return _value;
                        }
                        public void setValue(String value)
                        {
                            _value.setValue(value);
                        }
                    }
                }
            }
        }

        private WafersDetailsSelection _wafersDetailsSelection = (WafersDetailsSelection)addCsNode(new WafersDetailsSelection());

        public WafersDetailsSelection getWafersDetailsSelection()
        {
            return _wafersDetailsSelection;
        }
        public void setWafersDetailsSelection(WafersDetailsSelection value)
        {
            _wafersDetailsSelection=value;
        }

        public static class WafersDetailsSelection extends CsNode
        {
            public WafersDetailsSelection()
            {
                super("WafersDetailsSelection");
            }

            public WafersDetailsSelection(CsNode node)
            {
                super(node);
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
        }
    }

    public TiLotRejectsInProcessRequestDto()
    {
        super("__service");
        setServiceType("LotRejectsInProcess");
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
