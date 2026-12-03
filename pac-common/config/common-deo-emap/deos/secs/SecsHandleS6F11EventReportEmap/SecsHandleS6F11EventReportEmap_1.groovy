/*
 * Copyright (c) 2026 Texas Instruments Incorporated
 * All Rights Reserved.
 *
 * This software is the confidential and proprietary information of
 * Texas Instruments Incorporated ("Confidential Information").
 * You shall not disclose such Confidential Information and shall use
 * it only in accordance with the terms of the license agreement you
 * entered into with Texas Instruments.
 *
 * TEXAS INSTRUMENTS MAKES NO REPRESENTATIONS OR WARRANTIES ABOUT THE
 * SUITABILITY OF THE SOFTWARE, EITHER EXPRESS OR IMPLIED, INCLUDING
 * BUT NOT LIMITED TO THE IMPLIED WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE, OR NON-INFRINGEMENT.
 */

package secs.SecsHandleS6F11EventReportEmap

import com.ti.pac.secs.SecsUtil
import de.znt.pac.PacConfig
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.domainobject.message.MessageManager
import de.znt.services.secs.dto.S6F12EventReportAcknowledge
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_EMAP
import de.znt.zsecs.SecsMessage
import de.znt.zsecs.composite.SecsComposite
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

import java.util.concurrent.ConcurrentHashMap

/**
 * SECS Handler for S6F11 Event Report - EMAP Strip Map Upload
 *
 * This handler processes S6F11 (Event Report) messages from equipment that have strip map
 * upload event(s). It filters incoming S6F11 messages based on configured Collection
 * Event IDs (CEIDs) and routes strip map upload events to the EMAP system for processing.
 *
 * <h2>Purpose</h2>
 * - Intercepts S6F11 Event Report messages from equipment
 * - Filters events by CEID to identify strip map upload events
 * - Routes strip map upload events to the TiOutbound_EMAP handler
 * - Provides acknowledgment (S6F12) back to equipment
 *
 * <h2>Configuration</h2>
 * <ul>
 *   <li><b>eMap.StripMapUpload.CEIDs</b> - Comma-separated list of CEIDs that trigger strip map upload processing
 *       <br>Example: eMap.StripMapUpload.CEIDs=101,102,103</li>
 *   <li><b>SecsAutoReply.S6F12</b> - If configured (not blank), automatically replies without processing.
 *       Should normally be empty for proper event handling.</li>
 * </ul>
 *
 * <h2>Processing Flow</h2>
 * <ol>
 *   <li>Receives S6F11 Event Report from equipment</li>
 *   <li>Checks if SecsAutoReply.S6F12 is configured (if yes, sends GOOD_ACK and exits)</li>
 *   <li>Validates CEID configuration exists</li>
 *   <li>Extracts CEID from S6F11 message</li>
 *   <li>Compares CEID against configured strip map upload CEIDs</li>
 *   <li>If CEID matches:
 *     <ul>
 *       <li>Invokes TiOutbound_EMAP.handleS6F11StripMapUpload()</li>
 *       <li>Returns result from EMAP handler</li>
 *     </ul>
 *   </li>
 *   <li>If CEID doesn't match: sends GOOD_ACK and allows normal event processing</li>
 *   <li>On error: sends BAD_ACK and logs error details</li>
 * </ol>
 *
 * <h2>Return Codes</h2>
 * <ul>
 *   <li><b>GOOD_ACK (0)</b> - Event acknowledged successfully</li>
 *   <li><b>BAD_ACK (1)</b> - Event processing failed</li>
 * </ul>
 *
 * <h2>Integration Points</h2>
 * <ul>
 *   <li><b>TiOutbound_EMAP</b> - Main EMAP scenario handler for strip map upload processing</li>
 *   <li><b>Equipment SECS Interface</b> - Receives S6F11, sends S6F12</li>
 * </ul>
 *
 * @see TiOutbound_EMAP#handleS6F11StripMapUpload(SecsMessage, Map<String,Object>)
 * @since 2026
 */
@CompileStatic
@Deo(description = '''
 SECS Handler for S6F11 Event Report - EMAP Strip Map Upload
 
 This handler processes S6F11 (Event Report) messages from equipment that have strip map
 upload event. It filters incoming S6F11 messages based on configured Collection
 Event IDs (CEIDs) and routes strip map upload events to the EMAP system for processing.
''',
delegates = [
        @DeoTriggerReference(
                id = TiOutbound_EMAP.TRIGGER_S6F11_UPLOAD_STRIPMAP,
                category = TiOutbound.CATEGORY_EMAP,
                provider = TiOutbound.PROVIDER
        )
])
class SecsHandleS6F11EventReportEmap_1 {
    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_EMAP")
    private TiOutbound_EMAP tiOutboundEMAP

    @DeoBinding(id = "UILogger")
    private MessageManager uiLogger

    // Configuration property key for strip map upload CEIDs
    public static final String UPLOADSTRIPMAP_CEID_PROPERTY_KEY = "eMap.StripMapUpload.CEIDs"

    // S6F12 acknowledgment codes
    public static final int GOOD_ACK = 0  // Successful acknowledgment
    public static final int BAD_ACK = 1   // Failed acknowledgment

    /**
     * Executes the S6F11 event report handler for EMAP strip map upload events.
     *
     * @param secsMessage The incoming S6F11 Event Report message from equipment
     * @return S6F12 acknowledgment message (GOOD_ACK or BAD_ACK), or result from EMAP handler
     */
    @DeoExecute(input = ["SecsMessage"], result = "Result")
    public SecsMessage execute(SecsMessage secsMessage) {

        // Check if auto-reply is configured - if so, bypass normal processing
        String autoReply = PacConfig.getStringProperty("SecsAutoReply.S6F12", "")
        if (!autoReply.isBlank()) {
            String error = "SecsAutoReply.S6F12 property configuration is not blank: " + autoReply
            logger.error(error)
            return sendReply(secsMessage, GOOD_ACK)
        }

        // Load configured CEIDs for strip map upload events
        List<String> uploadStripMapCeids = TiConfig.getListProperty(UPLOADSTRIPMAP_CEID_PROPERTY_KEY,",",
                String.class, Collections.<String>emptyList())

        // If no CEIDs configured, skip processing and acknowledge
        if (uploadStripMapCeids.isEmpty()) {
            logger.warn("StripMapUpload CEID not configured.")
            return sendReply(secsMessage, GOOD_ACK)
        }

        SecsComposite rootList = (SecsComposite) secsMessage.getData();

        // Extract CEID from S6F11 message (item 2 in the list structure)
        String ceid;
        try {
            ceid = SecsUtil.extract(rootList, String.class, 1);

        } catch (Exception ex) {
            logger.error("Unexpected S6F11 structure. Unable to retrieve CEID. ${ex.getMessage()}")
            return sendReply(secsMessage, GOOD_ACK)
        }

        logger.debug("S6F11 received with CEID: ${ceid}, configured StripMapUpload CEID: ${uploadStripMapCeids}")

        // Filter: only process if CEID matches configured strip map upload CEID
        if (!uploadStripMapCeids.contains(ceid)) {
            logger.info("S6F11 CEID ${ceid} does not match StripMapUpload CEID ${uploadStripMapCeids}. Allowing normal event processing.")
            return sendReply(secsMessage, GOOD_ACK)
        }

        // CEID matches - log and proceed with EMAP strip map upload processing
        logger.info("S6F11 StripMapUpload event detected (CEID: ${ceid}). Processing...")

        try {
            // Delegate to TiOutbound_EMAP handler for strip map upload business logic
            Map<String, Object> parameters = new ConcurrentHashMap<>()
            SecsMessage result = tiOutboundEMAP.handleS6F11StripMapUpload(secsMessage, parameters)
            logger.info("S6F11 StripMapUpload processing completed successfully. Result: ${result}")
            return result

        } catch (Exception ex) {
            // Log error and notify UI on processing failure
            logger.error("Failed to process S6F11 StripMapUpload: ${ex.getMessage()}", ex)
            uiLogger.error("Failed to process S6F11 StripMapUpload: " + ex.getMessage())
            return sendReply(secsMessage, BAD_ACK)
        }
    }

    /**
     * Builds and returns an S6F12 Event Report Acknowledge message.
     *
     * @param primary The original S6F11 message to reply to
     * @param ackc6 Acknowledgment code (0 = GOOD_ACK, 1 = BAD_ACK)
     * @return S6F12 acknowledgment message ready to send to equipment
     */
    private static SecsMessage sendReply(SecsMessage primary, int ackc6) {
        def secondary = new S6F12EventReportAcknowledge()
        secondary.setSecsDeviceId(primary.getDeviceId())
        secondary.setACKC6((byte) ackc6)
        SecsMessage reply = secondary.buildMessage()
        return reply
    }


}
