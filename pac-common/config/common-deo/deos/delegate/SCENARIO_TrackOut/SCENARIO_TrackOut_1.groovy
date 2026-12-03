package delegate.SCENARIO_TrackOut

import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.deo.trigger.DeoEventDispatcher
import de.znt.pac.uiflow.pages.TiOperatorMainPage
import de.znt.pac.uiflow.pages.TiWipBasePage
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Delegate to GUI/WIPOperation/TrackOut.
''',
        delegates = [
                @DeoTriggerReference(id = TiWipBasePage.DEO_TRIGGER_TRACK_OUT, category = TiWipBasePage.DEO_TRIGGER_CATEGORY, provider = TiOperatorMainPage.DEO_TRIGGER_PROVIDER)
        ])
class SCENARIO_TrackOut_1 {

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "DeoEventDispatcher")
    DeoEventDispatcher deoEventDispatcher

    @DeoBinding(id = "TiProcessJobManager")
    TiProcessJobManager tiProcessJobManager

    @DeoExecute()
    public void execute() {
        def processJobList = tiProcessJobManager.getProcessJobs()
        if (!processJobList.isEmpty() && processJobList != null){
            def tiProcessJob = processJobList.get(0)
            def mainContainerOpt = tiProcessJob.getMainContainer()
            if (mainContainerOpt.isPresent()) {
                def tiContainer = mainContainerOpt.get()
                Map<String, Object> bindingMap = new HashMap<>()
                bindingMap.put(TiOperatorMainPage.DEO_PARAMETER_CONTAINER, tiContainer)
                bindingMap.put(TiOperatorMainPage.DEO_PARAMETER_PROCESS_JOB, tiProcessJob)
                deoEventDispatcher.notifyEvent(TiOperatorMainPage.DEO_TRIGGER_PROVIDER, TiWipBasePage.DEO_TRIGGER_CATEGORY, TiWipBasePage.DEO_TRIGGER_TRACK_OUT, bindingMap)
            } else {
                throw new DeoExecutionException("Lot not found")
            }
        } else {
            throw new DeoExecutionException("Process Job not found")
        }
    }
}