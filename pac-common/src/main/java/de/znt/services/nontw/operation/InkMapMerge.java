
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
 *         &amp;lt;element name="IncomingFabMap" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="ProbePath" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="ProbeMap" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="DestPath" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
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
    "incomingFabMap",
    "probePath",
    "probeMap",
    "destPath"
})
@XmlRootElement(name = "InkMapMerge")
public class InkMapMerge {

    @XmlElement(name = "IncomingFabMap")
    protected String incomingFabMap;
    @XmlElement(name = "ProbePath")
    protected String probePath;
    @XmlElement(name = "ProbeMap")
    protected String probeMap;
    @XmlElement(name = "DestPath")
    protected String destPath;

    /**
     * Gets the value of the incomingFabMap property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getIncomingFabMap() {
        return incomingFabMap;
    }

    /**
     * Sets the value of the incomingFabMap property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setIncomingFabMap(String value) {
        this.incomingFabMap = value;
    }

    /**
     * Gets the value of the probePath property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getProbePath() {
        return probePath;
    }

    /**
     * Sets the value of the probePath property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setProbePath(String value) {
        this.probePath = value;
    }

    /**
     * Gets the value of the probeMap property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getProbeMap() {
        return probeMap;
    }

    /**
     * Sets the value of the probeMap property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setProbeMap(String value) {
        this.probeMap = value;
    }

    /**
     * Gets the value of the destPath property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getDestPath() {
        return destPath;
    }

    /**
     * Sets the value of the destPath property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setDestPath(String value) {
        this.destPath = value;
    }

}
