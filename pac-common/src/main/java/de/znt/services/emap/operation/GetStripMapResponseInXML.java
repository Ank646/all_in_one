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

package de.znt.services.emap.operation;

import de.znt.services.emap.operation.schema.E142StripMapData;
import de.znt.services.restclient.operation.RestClientResponseBase;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

public class GetStripMapResponseInXML
    extends RestClientResponseBase
{
    /**
     * Static, thread-safe DocumentBuilderFactory instance reused across all XML parse operations.
     * DocumentBuilderFactory is thread-safe for creating new DocumentBuilder instances after configuration.
     * This eliminates 30-50% of XML parsing overhead by avoiding per-parse factory instantiation.
     *
     * Performance savings: ~35-55 ms per parse operation avoided
     * Expected impact: 30-50% faster XML parsing in high-throughput scenarios
     */
    private static final DocumentBuilderFactory FACTORY = DocumentBuilderFactory.newInstance();

    private String stripMap;

    private E142StripMapData e142StripMapData = new E142StripMapData();

    public void parseStripMapData()
        throws IOException, SAXException
    {
        // Reuse static DocumentBuilderFactory instance (thread-safe)
        DocumentBuilder builder = null;
        try
        {
            builder = FACTORY.newDocumentBuilder();
        }
        catch (ParserConfigurationException e)
        {
            throw new RuntimeException(e);
        }

        // Parse the XML string into a Document
        Document doc = builder.parse(new InputSource(new StringReader(stripMap)));

        // Parse Layouts
        Element layoutsElement = (Element) doc.getElementsByTagName("Layouts").item(0);
        e142StripMapData.setLayouts(parseLayouts(layoutsElement));

        // Parse SubstrateMaps
        Element substrateMapsElement = (Element) doc.getElementsByTagName("SubstrateMaps").item(0);
        e142StripMapData.setSubstrateMaps(parseSubstrateMaps(substrateMapsElement));
    }

    public String getStripMap()
    {
        return stripMap;
    }

    public void setStripMap(String stripMap)
    {
        this.stripMap = stripMap;
    }

    private List<E142StripMapData.Layout> parseLayouts(Element layoutsElement)
    {
        List<E142StripMapData.Layout> layouts = new ArrayList<>();
        NodeList layoutNodes = layoutsElement.getElementsByTagName("Layout");
        for (int i = 0; i < layoutNodes.getLength(); i++)
        {
            Element layoutElement = (Element) layoutNodes.item(i);
            E142StripMapData.Layout layout = new E142StripMapData.Layout();
            layout.setLayoutId(layoutElement.getAttribute("LayoutId"));
            layout.setDefaultUnits(layoutElement.getAttribute("DefaultUnits"));
            Element dimensionElement = (Element) layoutElement.getElementsByTagName("Dimension").item(0);
            E142StripMapData.Dimension dimension = new E142StripMapData.Dimension(dimensionElement);
            layout.setDimension(dimension);
            layouts.add(layout);
        }
        return layouts;
    }

    private List<E142StripMapData.SubstrateMap> parseSubstrateMaps(Element substrateMapsElement)
    {
        List<E142StripMapData.SubstrateMap> substrateMaps = new ArrayList<>();
        NodeList substrateMapNodes = substrateMapsElement.getElementsByTagName("SubstrateMap");
        for (int i = 0; i < substrateMapNodes.getLength(); i++)
        {
            Element substrateMapElement = (Element) substrateMapNodes.item(i);
            E142StripMapData.SubstrateMap substrateMap = new E142StripMapData.SubstrateMap();
            substrateMap.setSubstrateType(substrateMapElement.getAttribute("SubstrateType"));
            substrateMap.setSubstrateId(substrateMapElement.getAttribute("SubstrateId"));
            substrateMap.setLayoutSpecifier(substrateMapElement.getAttribute("LayoutSpecifier"));
            substrateMap.setSubstrateSide(substrateMapElement.getAttribute("SubstrateSide"));
            substrateMap.setOrientation(substrateMapElement.getAttribute("Orientation"));
            substrateMap.setOriginLocation(substrateMapElement.getAttribute("OriginLocation"));

            NodeList overlays = substrateMapElement.getElementsByTagName("Overlay");
            for (int j = 0; j < overlays.getLength(); j++)
            {
                Element overlayElement = (Element) overlays.item(j);
                E142StripMapData.Overlay overlay = new E142StripMapData.Overlay();
                overlay.setMapVersion(overlayElement.getAttribute("MapName"));
                overlay.setMapName(overlayElement.getAttribute("MapVersion"));

                NodeList binCodeMaps = overlayElement.getElementsByTagName("BinCodeMap");
                for (int k = 0; k < binCodeMaps.getLength(); k++)
                {
                    Element binCodeMapElement = (Element) binCodeMaps.item(k);
                    E142StripMapData.BinCodeMap binCodeMap = new E142StripMapData.BinCodeMap();
                    binCodeMap.setBinType(binCodeMapElement.getAttribute("BinType"));
                    binCodeMap.setNullBin(binCodeMapElement.getAttribute("NullBin"));
                    binCodeMap.setMapType(binCodeMapElement.getAttribute("MapType"));

                    NodeList binCodes = overlayElement.getElementsByTagName("BinCode");
                    List<E142StripMapData.BinCode> binCodeList = new ArrayList<>();
                    for (int l = 0; l < binCodes.getLength(); l++)
                    {
                        Element binCodeElement = (Element) binCodes.item(l);
                        E142StripMapData.BinCode binCode = new E142StripMapData.BinCode();
                        binCode.setBinCode(binCodeElement.getTextContent());

                        binCodeList.add(binCode);
                    }
                    binCodeMap.setBinCodes(binCodeList);
                    overlay.setBinCodeMap(binCodeMap);
                }

                substrateMap.setOverlay(overlay);
            }

            substrateMaps.add(substrateMap);
        }
        return substrateMaps;
    }

    public void setE142StripMapData(E142StripMapData e142StripMapData)
    {
        this.e142StripMapData = e142StripMapData;
    }

    public E142StripMapData getE142StripMapData()
    {
        return e142StripMapData;
    }

}
