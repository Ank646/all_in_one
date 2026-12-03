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

public abstract class TiEquipmentMaterialSetupRequestDto<T extends TiEquipmentMaterialSetupResponseDto>
    extends CsRequest<T>
{

    private InputData _inputData = (InputData) addCsNode(new InputData());

    public InputData getInputData()
    {
        return _inputData;
    }

    public void setInputData(InputData value)
    {
        _inputData = value;
    }

    public static class InputData
        extends CsNode
    {
        public InputData()
        {
            super("__inputData");
        }

        public InputData(CsNode node)
        {
            super(node);
        }

        private CsParameter _resource = initNameChildParameter("Resource", false);

        public String getResource()
        {
            return _resource.getValue();
        }

        public CsParameter getResourceCsElement()
        {
            return _resource;
        }

        public void setResource(String value)
        {
            _resource.setValue(value);
        }

        private CsParameter _materialLotName = initChildParameter("MaterialLotName", false);

        public String getMaterialLotName()
        {
            return _materialLotName.getValue();
        }

        public CsParameter getMaterialLotNameCsElement()
        {
            return _materialLotName;
        }

        public void setMaterialLotName(String value)
        {
            _materialLotName.setValue(value);
        }

        private CsParameter _autoCombineInventory = initChildParameter("AutoCombineInventory", false);

        public String getAutoCombineInventory()
        {
            return _autoCombineInventory.getValue();
        }

        public CsParameter getAutoCombineInventoryCsElement()
        {
            return _autoCombineInventory;
        }

        public void setAutoCombineInventory(String value)
        {
            _autoCombineInventory.setValue(value);
        }

        private CsParameter _autoReturnMaterial = initChildParameter("AutoReturnMaterial", false);

        public String getAutoReturnMaterial()
        {
            return _autoReturnMaterial.getValue();
        }

        public CsParameter getAutoReturnMaterialCsElement()
        {
            return _autoReturnMaterial;
        }

        public void setAutoReturnMaterial(String value)
        {
            _autoReturnMaterial.setValue(value);
        }

        private Details _details = (Details) addCsNodeList(new Details());

        public Details getDetails()
        {
            return _details;
        }

        public static class Details
            implements CsSerializeable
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
                while (listIterator.hasNext())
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
                        addDetailsItem().parseDom((Element) item);
                    }
                }
            }

            public static class DetailsItem
                extends CsNode
            {

                public DetailsItem()
                {

                    super("__listItem");

                }

                private CsParameter _invoiceNumber = initChildParameter("InvoiceNumber", false);

                public String getInvoiceNumber()
                {
                    return _invoiceNumber.getValue();
                }

                public CsParameter getInvoiceNumberCsElement()
                {
                    return _invoiceNumber;
                }

                public void setInvoiceNumber(String value)
                {
                    _invoiceNumber.setValue(value);
                }

                private CsParameter _manufacturerExpiryDate = initChildParameter("ManufacturerExpiryDate", false);

                public String getManufacturerExpiryDate()
                {
                    return _manufacturerExpiryDate.getValue();
                }

                public CsParameter getManufacturerExpiryDateCsElement()
                {
                    return _manufacturerExpiryDate;
                }

                public void setManufacturerExpiryDate(String value)
                {
                    _manufacturerExpiryDate.setValue(value);
                }

                private CsParameter _materialLotName = initChildParameter("MaterialLotName", false);

                public String getMaterialLotName()
                {
                    return _materialLotName.getValue();
                }

                public CsParameter getMaterialLotNameCsElement()
                {
                    return _materialLotName;
                }

                public void setMaterialLotName(String value)
                {
                    _materialLotName.setValue(value);
                }

                private CsParameter _qty = initChildParameter("Qty", false);

                public String getQty()
                {
                    return _qty.getValue();
                }

                public CsParameter getQtyCsElement()
                {
                    return _qty;
                }

                public void setQty(String value)
                {
                    _qty.setValue(value);
                }

                private CsParameter _qty2 = initChildParameter("Qty2", false);

                public String getQty2()
                {
                    return _qty2.getValue();
                }

                public CsParameter getQty2CsElement()
                {
                    return _qty2;
                }

                public void setQty2(String value)
                {
                    _qty2.setValue(value);
                }

                private CsParameter _referenceDesignator = initChildParameter("ReferenceDesignator", false);

                public String getReferenceDesignator()
                {
                    return _referenceDesignator.getValue();
                }

                public CsParameter getReferenceDesignatorCsElement()
                {
                    return _referenceDesignator;
                }

                public void setReferenceDesignator(String value)
                {
                    _referenceDesignator.setValue(value);
                }

                private CsParameter _vendorLotNumber = initChildParameter("VendorLotNumber", false);

                public String getVendorLotNumber()
                {
                    return _vendorLotNumber.getValue();
                }

                public CsParameter getVendorLotNumberCsElement()
                {
                    return _vendorLotNumber;
                }

                public void setVendorLotNumber(String value)
                {
                    _vendorLotNumber.setValue(value);
                }

                private CsParameter _withdrawalTimestamp = initChildParameter("WithdrawalTimestamp", false);

                public String getWithdrawalTimestamp()
                {
                    return _withdrawalTimestamp.getValue();
                }

                public CsParameter getWithdrawalTimestampCsElement()
                {
                    return _withdrawalTimestamp;
                }

                public void setWithdrawalTimestamp(String value)
                {
                    _withdrawalTimestamp.setValue(value);
                }

                private MaterialPart _materialPart = (MaterialPart) addCsNode(new MaterialPart());

                public MaterialPart getMaterialPart()
                {
                    return _materialPart;
                }

                public void setMaterialPart(MaterialPart value)
                {
                    _materialPart = value;
                }

                public static class MaterialPart
                    extends CsNode
                {
                    public MaterialPart()
                    {
                        super("MaterialPart");
                    }

                    public MaterialPart(CsNode node)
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

                    private CsParameter _rev = initChildParameter("__rev", false);

                    public String getRev()
                    {
                        return _rev.getValue();
                    }

                    public CsParameter getRevCsElement()
                    {
                        return _rev;
                    }

                    public void setRev(String value)
                    {
                        _rev.setValue(value);
                    }

                    private CsParameter _useROR = initChildParameter("__useROR", false);

                    public String getUseROR()
                    {
                        return _useROR.getValue();
                    }

                    public CsParameter getUseRORCsElement()
                    {
                        return _useROR;
                    }

                    public void setUseROR(String value)
                    {
                        _useROR.setValue(value);
                    }

                }

            }

        }

    }

    private Execute _execute = (Execute) addCsNode(new Execute());

    public Execute getExecute()
    {
        return _execute;
    }

    public void setExecute(Execute value)
    {
        _execute = value;
    }

    public static class Execute
        extends CsNode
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

    private RequestData _requestData = (RequestData) addCsNode(new RequestData());

    public RequestData getRequestData()
    {
        return _requestData;
    }

    public void setRequestData(RequestData value)
    {
        _requestData = value;
    }

    public static class RequestData
        extends CsNode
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

        private CsParameter _lotsInProcess = initChildParameter("LotsInProcess", false);

        public String getLotsInProcess()
        {
            return _lotsInProcess.getValue();
        }

        public CsParameter getLotsInProcessCsElement()
        {
            return _lotsInProcess;
        }

        public void setLotsInProcess(String value)
        {
            _lotsInProcess.setValue(value);
        }

        private EquipmentMaterials _equipmentMaterials = (EquipmentMaterials) addCsNode(new EquipmentMaterials());

        public EquipmentMaterials getEquipmentMaterials()
        {
            return _equipmentMaterials;
        }

        public void setEquipmentMaterials(EquipmentMaterials value)
        {
            _equipmentMaterials = value;
        }

        public static class EquipmentMaterials
            extends CsNode
        {
            public EquipmentMaterials()
            {
                super("EquipmentMaterials");
            }

            public EquipmentMaterials(CsNode node)
            {
                super(node);
            }

            private CsParameter _displayName = initChildParameter("DisplayName", false);

            public String getDisplayName()
            {
                return _displayName.getValue();
            }

            public CsParameter getDisplayNameCsElement()
            {
                return _displayName;
            }

            public void setDisplayName(String value)
            {
                _displayName.setValue(value);
            }

            private CsParameter _materialPartRevision = initChildParameter("MaterialPartRevision", false);

            public String getMaterialPartRevision()
            {
                return _materialPartRevision.getValue();
            }

            public CsParameter getMaterialPartRevisionCsElement()
            {
                return _materialPartRevision;
            }

            public void setMaterialPartRevision(String value)
            {
                _materialPartRevision.setValue(value);
            }

            private CsParameter _qty2 = initChildParameter("Qty2", false);

            public String getQty2()
            {
                return _qty2.getValue();
            }

            public CsParameter getQty2CsElement()
            {
                return _qty2;
            }

            public void setQty2(String value)
            {
                _qty2.setValue(value);
            }

            private CsParameter _referenceDesignator = initChildParameter("ReferenceDesignator", false);

            public String getReferenceDesignator()
            {
                return _referenceDesignator.getValue();
            }

            public CsParameter getReferenceDesignatorCsElement()
            {
                return _referenceDesignator;
            }

            public void setReferenceDesignator(String value)
            {
                _referenceDesignator.setValue(value);
            }

            private CsParameter _qty = initChildParameter("Qty", false);

            public String getQty()
            {
                return _qty.getValue();
            }

            public CsParameter getQtyCsElement()
            {
                return _qty;
            }

            public void setQty(String value)
            {
                _qty.setValue(value);
            }

            private CsParameter _materialPartName = initChildParameter("MaterialPartName", false);

            public String getMaterialPartName()
            {
                return _materialPartName.getValue();
            }

            public CsParameter getMaterialPartNameCsElement()
            {
                return _materialPartName;
            }

            public void setMaterialPartName(String value)
            {
                _materialPartName.setValue(value);
            }

            private CsParameter _txnTimestamp = initChildParameter("TxnTimestamp", false);

            public String getTxnTimestamp()
            {
                return _txnTimestamp.getValue();
            }

            public CsParameter getTxnTimestampCsElement()
            {
                return _txnTimestamp;
            }

            public void setTxnTimestamp(String value)
            {
                _txnTimestamp.setValue(value);
            }

            private CsParameter _username = initChildParameter("Username", false);

            public String getUsername()
            {
                return _username.getValue();
            }

            public CsParameter getUsernameCsElement()
            {
                return _username;
            }

            public void setUsername(String value)
            {
                _username.setValue(value);
            }

            private CsParameter _withdrawalTimestamp = initChildParameter("WithdrawalTimestamp", false);

            public String getWithdrawalTimestamp()
            {
                return _withdrawalTimestamp.getValue();
            }

            public CsParameter getWithdrawalTimestampCsElement()
            {
                return _withdrawalTimestamp;
            }

            public void setWithdrawalTimestamp(String value)
            {
                _withdrawalTimestamp.setValue(value);
            }

            private CsParameter _manufacturerExpiryDate = initChildParameter("ManufacturerExpiryDate", false);

            public String getManufacturerExpiryDate()
            {
                return _manufacturerExpiryDate.getValue();
            }

            public CsParameter getManufacturerExpiryDateCsElement()
            {
                return _manufacturerExpiryDate;
            }

            public void setManufacturerExpiryDate(String value)
            {
                _manufacturerExpiryDate.setValue(value);
            }

            private CsParameter _invoiceNumber = initChildParameter("InvoiceNumber", false);

            public String getInvoiceNumber()
            {
                return _invoiceNumber.getValue();
            }

            public CsParameter getInvoiceNumberCsElement()
            {
                return _invoiceNumber;
            }

            public void setInvoiceNumber(String value)
            {
                _invoiceNumber.setValue(value);
            }

            private CsParameter _referenceAttributeNumber = initChildParameter("ReferenceAttributeNumber", false);

            public String getReferenceAttributeNumber()
            {
                return _referenceAttributeNumber.getValue();
            }

            public CsParameter getReferenceAttributeNumberCsElement()
            {
                return _referenceAttributeNumber;
            }

            public void setReferenceAttributeNumber(String value)
            {
                _referenceAttributeNumber.setValue(value);
            }

            private CsParameter _displaySequence = initChildParameter("DisplaySequence", false);

            public String getDisplaySequence()
            {
                return _displaySequence.getValue();
            }

            public CsParameter getDisplaySequenceCsElement()
            {
                return _displaySequence;
            }

            public void setDisplaySequence(String value)
            {
                _displaySequence.setValue(value);
            }

            private CsParameter _vendorName = initChildParameter("VendorName", false);

            public String getVendorName()
            {
                return _vendorName.getValue();
            }

            public CsParameter getVendorNameCsElement()
            {
                return _vendorName;
            }

            public void setVendorName(String value)
            {
                _vendorName.setValue(value);
            }

            private CsParameter _materialLotName = initChildParameter("MaterialLotName", false);

            public String getMaterialLotName()
            {
                return _materialLotName.getValue();
            }

            public CsParameter getMaterialLotNameCsElement()
            {
                return _materialLotName;
            }

            public void setMaterialLotName(String value)
            {
                _materialLotName.setValue(value);
            }

            private CsParameter _thawingTimestamp = initChildParameter("ThawingTimestamp", false);

            public String getThawingTimestamp()
            {
                return _thawingTimestamp.getValue();
            }

            public CsParameter getThawingTimestampCsElement()
            {
                return _thawingTimestamp;
            }

            public void setThawingTimestamp(String value)
            {
                _thawingTimestamp.setValue(value);
            }

            private CsParameter _vendor = initChildParameter("Vendor", false);

            public String getVendor()
            {
                return _vendor.getValue();
            }

            public CsParameter getVendorCsElement()
            {
                return _vendor;
            }

            public void setVendor(String value)
            {
                _vendor.setValue(value);
            }

            private CsParameter _vendorLotNumber = initChildParameter("VendorLotNumber", false);

            public String getVendorLotNumber()
            {
                return _vendorLotNumber.getValue();
            }

            public CsParameter getVendorLotNumberCsElement()
            {
                return _vendorLotNumber;
            }

            public void setVendorLotNumber(String value)
            {
                _vendorLotNumber.setValue(value);
            }

            private MaterialPart _materialPart = (MaterialPart) addCsNode(new MaterialPart());

            public MaterialPart getMaterialPart()
            {
                return _materialPart;
            }

            public void setMaterialPart(MaterialPart value)
            {
                _materialPart = value;
            }

            public static class MaterialPart
                extends CsNode
            {
                public MaterialPart()
                {
                    super("MaterialPart");
                }

                public MaterialPart(CsNode node)
                {
                    super(node);
                }

                private CsParameter _materialType = initChildParameter("MaterialType", false);

                public String getMaterialType()
                {
                    return _materialType.getValue();
                }

                public CsParameter getMaterialTypeCsElement()
                {
                    return _materialType;
                }

                public void setMaterialType(String value)
                {
                    _materialType.setValue(value);
                }

            }

        }

        private MaterialLotDetails _materialLotDetails = (MaterialLotDetails) addCsNodeList(new MaterialLotDetails());

        public MaterialLotDetails getMaterialLotDetails()
        {
            return _materialLotDetails;
        }

        public static class MaterialLotDetails
            implements CsSerializeable
        {
            private List<MaterialLotDetailsItem> _materialLotDetailsItems = new ArrayList<MaterialLotDetailsItem>();

            public Iterator<MaterialLotDetailsItem> getMaterialLotDetailsItems()
            {
                return _materialLotDetailsItems.iterator();
            }

            public MaterialLotDetailsItem addMaterialLotDetailsItem()
            {
                MaterialLotDetailsItem item = new MaterialLotDetailsItem();
                _materialLotDetailsItems.add(item);
                return item;
            }

            @Override
            public String getElementId()
            {
                return "MaterialLotDetails";
            }

            @Override
            public Element buildDom(Document xmlDoc, Element parentNode)
            {
                Element thisNode = xmlDoc.createElement(getElementId());
                parentNode.appendChild(thisNode);

                Iterator<MaterialLotDetailsItem> listIterator = getMaterialLotDetailsItems();
                while (listIterator.hasNext())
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
                        addMaterialLotDetailsItem().parseDom((Element) item);
                    }
                }
            }

            public static class MaterialLotDetailsItem
                extends CsNode
            {

                public MaterialLotDetailsItem()
                {

                    super("__listItem");

                }

                private CsParameter _expiryTimestamp = initChildParameter("ExpiryTimestamp", false);

                public String getExpiryTimestamp()
                {
                    return _expiryTimestamp.getValue();
                }

                public CsParameter getExpiryTimestampCsElement()
                {
                    return _expiryTimestamp;
                }

                public void setExpiryTimestamp(String value)
                {
                    _expiryTimestamp.setValue(value);
                }

                private CsParameter _invoiceNumber = initChildParameter("InvoiceNumber", false);

                public String getInvoiceNumber()
                {
                    return _invoiceNumber.getValue();
                }

                public CsParameter getInvoiceNumberCsElement()
                {
                    return _invoiceNumber;
                }

                public void setInvoiceNumber(String value)
                {
                    _invoiceNumber.setValue(value);
                }

                private CsParameter _manufacturerExpiryDate = initChildParameter("ManufacturerExpiryDate", false);

                public String getManufacturerExpiryDate()
                {
                    return _manufacturerExpiryDate.getValue();
                }

                public CsParameter getManufacturerExpiryDateCsElement()
                {
                    return _manufacturerExpiryDate;
                }

                public void setManufacturerExpiryDate(String value)
                {
                    _manufacturerExpiryDate.setValue(value);
                }

                private CsParameter _materialLotName = initChildParameter("MaterialLotName", false);

                public String getMaterialLotName()
                {
                    return _materialLotName.getValue();
                }

                public CsParameter getMaterialLotNameCsElement()
                {
                    return _materialLotName;
                }

                public void setMaterialLotName(String value)
                {
                    _materialLotName.setValue(value);
                }

                private CsParameter _qty = initChildParameter("Qty", false);

                public String getQty()
                {
                    return _qty.getValue();
                }

                public CsParameter getQtyCsElement()
                {
                    return _qty;
                }

                public void setQty(String value)
                {
                    _qty.setValue(value);
                }

                private CsParameter _qty2 = initChildParameter("Qty2", false);

                public String getQty2()
                {
                    return _qty2.getValue();
                }

                public CsParameter getQty2CsElement()
                {
                    return _qty2;
                }

                public void setQty2(String value)
                {
                    _qty2.setValue(value);
                }

                private CsParameter _referenceDesignator = initChildParameter("ReferenceDesignator", false);

                public String getReferenceDesignator()
                {
                    return _referenceDesignator.getValue();
                }

                public CsParameter getReferenceDesignatorCsElement()
                {
                    return _referenceDesignator;
                }

                public void setReferenceDesignator(String value)
                {
                    _referenceDesignator.setValue(value);
                }

                private CsParameter _thawingTimestamp = initChildParameter("ThawingTimestamp", false);

                public String getThawingTimestamp()
                {
                    return _thawingTimestamp.getValue();
                }

                public CsParameter getThawingTimestampCsElement()
                {
                    return _thawingTimestamp;
                }

                public void setThawingTimestamp(String value)
                {
                    _thawingTimestamp.setValue(value);
                }

                private CsParameter _vendor = initChildParameter("Vendor", false);

                public String getVendor()
                {
                    return _vendor.getValue();
                }

                public CsParameter getVendorCsElement()
                {
                    return _vendor;
                }

                public void setVendor(String value)
                {
                    _vendor.setValue(value);
                }

                private CsParameter _vendorLotNumber = initChildParameter("VendorLotNumber", false);

                public String getVendorLotNumber()
                {
                    return _vendorLotNumber.getValue();
                }

                public CsParameter getVendorLotNumberCsElement()
                {
                    return _vendorLotNumber;
                }

                public void setVendorLotNumber(String value)
                {
                    _vendorLotNumber.setValue(value);
                }

                private CsParameter _withdrawalTimestamp = initChildParameter("WithdrawalTimestamp", false);

                public String getWithdrawalTimestamp()
                {
                    return _withdrawalTimestamp.getValue();
                }

                public CsParameter getWithdrawalTimestampCsElement()
                {
                    return _withdrawalTimestamp;
                }

                public void setWithdrawalTimestamp(String value)
                {
                    _withdrawalTimestamp.setValue(value);
                }

                private MaterialPart _materialPart = (MaterialPart) addCsNode(new MaterialPart());

                public MaterialPart getMaterialPart()
                {
                    return _materialPart;
                }

                public void setMaterialPart(MaterialPart value)
                {
                    _materialPart = value;
                }

                public static class MaterialPart
                    extends CsNode
                {
                    public MaterialPart()
                    {
                        super("MaterialPart");
                    }

                    public MaterialPart(CsNode node)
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

                    private CsParameter _rev = initChildParameter("__rev", false);

                    public String getRev()
                    {
                        return _rev.getValue();
                    }

                    public CsParameter getRevCsElement()
                    {
                        return _rev;
                    }

                    public void setRev(String value)
                    {
                        _rev.setValue(value);
                    }

                    private CsParameter _useROR = initChildParameter("__useROR", false);

                    public String getUseROR()
                    {
                        return _useROR.getValue();
                    }

                    public CsParameter getUseRORCsElement()
                    {
                        return _useROR;
                    }

                    public void setUseROR(String value)
                    {
                        _useROR.setValue(value);
                    }

                }

            }

        }

    }

    public TiEquipmentMaterialSetupRequestDto()
    {
        super("__service");
        setServiceType("EquipmentMaterialsSetup");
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

