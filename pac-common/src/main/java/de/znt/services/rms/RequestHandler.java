//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by FernFlower decompiler)
//

package de.znt.services.rms;

import de.znt.pac.deo.BindingParameter;
import de.znt.pac.deo.error.DeoExecutionException;
import de.znt.pac.deo.trigger.DeoEventDispatcher;
import de.znt.pac.deo.trigger.TriggerIdentifier;
import de.znt.rms.jmsparser.base.ReplyBase;
import de.znt.rms.jmsparser.base.RequestBase;
import de.znt.rms.jmsparser.common.ParserEnum;
import de.znt.rms.jmsparser.common.ParserEnum.Status;
import de.znt.services.base.ExternalService;
import de.znt.services.base.ServiceException;
import de.znt.services.base.trigger.TriggerBindingData;
import de.znt.services.base.trigger.TriggerDescriptor;
import java.util.ArrayList;
import java.util.HashMap;

class RequestHandler {
    private final TriggerIdentifier _triggerIdentifier;
    private final ParserEnum.ServiceName _serviceName;
    private final String _triggerDescription;
    private final Class<? extends RequestBase> _requestClass;
    private final Class<?> _replyClass;

    public RequestHandler(String provider, String triggerCategory, String triggerId, String triggerDescription, ParserEnum.ServiceName serviceName, Class<? extends RequestBase> requestClass, Class<?> replyClass) {
        this._triggerDescription = triggerDescription;
        this._requestClass = requestClass;
        this._replyClass = replyClass;
        this._triggerIdentifier = new TriggerIdentifier(provider != null && !provider.isEmpty() ? provider : "RMS", triggerCategory, triggerId);
        this._serviceName = serviceName;
    }

    public boolean canHandleRequest(ParserEnum.ServiceName serviceName) {
        return serviceName == this._serviceName;
    }

    public TriggerDescriptor getTriggerDescriptor(final Class<?> serviceType) {
        ArrayList<BindingParameter> parameters = new ArrayList();
        parameters.add(BindingParameter.createBindingInputParameter("Service", RmsService.class));
        parameters.add(BindingParameter.createBindingInputParameter("Request", this._requestClass));
        parameters.add(BindingParameter.createBindingInputParameter("EquipmentName", String.class));
        parameters.add(BindingParameter.createBindingInputParameter("EquipmentService", this.getServiceInterfaceType(serviceType)));
        BindingParameter result = BindingParameter.createBindingResultParameter("Result", this._replyClass);
        TriggerBindingData triggerData = new TriggerBindingData(parameters, result);
        TriggerDescriptor triggerDescriptor = new TriggerDescriptor(this._triggerIdentifier, triggerData);
        triggerDescriptor.setDescription(this._triggerDescription);
        return triggerDescriptor;
    }

    public ReplyBase handleRequest(RequestBase request, RmsService service, String equipmentName, ExternalService equipmentService, DeoEventDispatcher deoEventDispatcher) throws ServiceException {
        try {
            HashMap<String, Object> runtimeParameters = new HashMap();
            runtimeParameters.put("Service", service);
            runtimeParameters.put("Request", request);
            runtimeParameters.put("EquipmentName", equipmentName);
            runtimeParameters.put("EquipmentService", equipmentService);
            Object result = deoEventDispatcher.notifyEvent(this._triggerIdentifier.getProvider(), this._triggerIdentifier.getCategory(), this._triggerIdentifier.getId(), runtimeParameters);
            ReplyBase reply;
            if (this._replyClass.isInstance(result)) {
                reply = (ReplyBase)this._replyClass.cast(result);
                if (reply.getMessageStatus() == null) {
                    reply.setMessageStatus(true, (long)Status.Successful.getValue(), "Success");
                }

                return reply;
            } else {
                reply = (ReplyBase)this._replyClass.getDeclaredConstructor().newInstance();
                reply.setMessageStatus(false, (long)Status.Unexpected_Error.getValue(), "The request handling did not yield any result");
                return reply;
            }
        } catch (DeoExecutionException var9) {
            throw new ServiceException("Executing the DEO failed", var9);
        } catch (Throwable var10) {
            throw new ServiceException("Could not convert given message to an instance of " + this._requestClass, var10);
        }
    }

    private Class<?> getServiceInterfaceType(Class<?> serviceType) {
        if (serviceType != null) {
            Class[] var2 = serviceType.getInterfaces();
            int var3 = var2.length;

            for(int var4 = 0; var4 < var3; ++var4) {
                Class<?> interfaceClazz = var2[var4];
                if (serviceType.getName().startsWith(interfaceClazz.getName())) {
                    return interfaceClazz;
                }
            }

            return serviceType;
        } else {
            return ExternalService.class;
        }
    }
}
