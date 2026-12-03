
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

package de.znt.services.nontw.operation;

import jakarta.xml.bind.annotation.*;


/**
 * &lt;p&gt;Java class for anonymous complex type.
 * 
 * &lt;p&gt;The following schema fragment specifies the expected content contained within this class.
 * 
 * &lt;pre&gt;
 * &amp;lt;complexType&amp;gt;
 *   &amp;lt;complexContent&amp;gt;
 *     &amp;lt;restriction base="{http://www.w3.org/2001/XMLSchema}anyType"&amp;gt;
 *       &amp;lt;sequence&amp;gt;
 *         &amp;lt;element name="ProberFolder" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="ControlMap" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *       &amp;lt;/sequence&amp;gt;
 *     &amp;lt;/restriction&amp;gt;
 *   &amp;lt;/complexContent&amp;gt;
 * &amp;lt;/complexType&amp;gt;
 * &lt;/pre&gt;
 * 
 * 
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "", propOrder = {
    "proberFolder",
    "controlMap"
})
@XmlRootElement(name = "AutoDownloadCM")
public class AutoDownloadCM {

    @XmlElement(name = "ProberFolder")
    protected String proberFolder;
    @XmlElement(name = "ControlMap")
    protected String controlMap;

    /**
     * Gets the value of the proberFolder property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getProberFolder() {
        return proberFolder;
    }

    /**
     * Sets the value of the proberFolder property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setProberFolder(String value) {
        this.proberFolder = value;
    }

    /**
     * Gets the value of the controlMap property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getControlMap() {
        return controlMap;
    }

    /**
     * Sets the value of the controlMap property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setControlMap(String value) {
        this.controlMap = value;
    }

}
