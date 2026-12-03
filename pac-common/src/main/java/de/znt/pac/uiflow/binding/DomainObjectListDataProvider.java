//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by FernFlower decompiler)
//

package de.znt.pac.uiflow.binding;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.data.provider.ListDataProvider;
import de.znt.pac.domainobject.DomainObject;
import de.znt.pac.domainobject.DomainObjectImpl;
import de.znt.pac.domainobject.DomainObjectManager;
import de.znt.pac.domainobject.DomainObjectSetImpl;
import de.znt.pac.domainobject.DomainObjectType;
import de.znt.pac.domainobject.observer.DomainObjectChangedEvent;
import de.znt.pac.domainobject.observer.DomainObjectEventListener;
import de.znt.pac.domainobject.observer.DomainObjectManagerChangedEvent;
import de.znt.pac.domainobject.observer.DomainObjectManagerEventListener;
import de.znt.pac.domainobject.observer.DomainObjectSetChangedEvent;
import de.znt.pac.uiflow.session.PacUI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.shared.Registration;

@SuppressWarnings("unchecked")
public class DomainObjectListDataProvider<DO extends DomainObject> extends ListDataProvider<DO> {
    private static final long serialVersionUID = 1L;
    private final Component _component;
    private final String _referenceListName;
    private final DomainObjectManager _domainObjectManager;
    private final DomainObjectType _domainObjectType;
    private final DomainObjectManagerEventListener _domainObjectManagerListener;
    protected final DomainObject _domainObject;
    protected final DomainObjectEventListener _domainObjectSetListener;
    private final DomainObjectEventListener _domainObjectChangedListener;
    private boolean _refreshEnabled;

    public DomainObjectListDataProvider(DomainObjectManager domainObjectManager, DomainObjectType domainObjectType, Component component) {
        super(Collections.synchronizedCollection(new ArrayList()));
        this._domainObjectManagerListener = new DomainObjectManagerAddRemoveListener();
        this._domainObjectSetListener = new DomainObjectSetAddRemoveListener();
        this._domainObjectChangedListener = new DomainObjectChangedListener();
        this._refreshEnabled = true;
        this._domainObjectManager = domainObjectManager;
        this._domainObjectType = domainObjectType;
        this._domainObject = null;
        this._component = component;
        this._referenceListName = "Elements";
        Iterator var4 = this._domainObjectManager.getAll(this._domainObjectType).iterator();

        while(var4.hasNext()) {
            DomainObject item = (DomainObject)var4.next();
            item.addListener(this._domainObjectChangedListener);
            this.getItems().add((DO) item);
        }

        this.refreshAllItems();
        domainObjectManager.addListener(this._domainObjectManagerListener);

        component.addDetachListener(e -> {
            this._domainObjectManager.removeListener(this._domainObjectManagerListener);
            for (DomainObject item : new ArrayList<>(this.getItems())) {
                item.removeListener(this._domainObjectChangedListener);
            }
        });

        VaadinSession mySession = VaadinSession.getCurrent();
        if (mySession != null) {
            // Session-scoped listener (not service-scoped). The previous
            // service-scoped registration anchored the lambda in a GC-root
            // (VaadinServletService.sessionDestroyListeners) which kept
            // this -> component -> UI -> VaadinSession alive forever and
            // blocked closeIdleSessions from reclaiming dead browser sessions.
            final Registration[] holder = new Registration[1];
            holder[0] = mySession.addSessionDestroyListener(e -> {
                this._domainObjectManager.removeListener(this._domainObjectManagerListener);
                if (holder[0] != null) {
                    holder[0].remove();
                    holder[0] = null;
                }
            });
        }
    }

    public DomainObjectListDataProvider(DomainObjectSetImpl<DO> domainObjectSet, Component component) {
        this((DomainObjectImpl)domainObjectSet, (String)"Elements", component);
    }

    public DomainObjectListDataProvider(DomainObjectImpl domainObject, String referenceListName, Component component) {
        super(Collections.synchronizedCollection(new ArrayList()));
        this._domainObjectManagerListener = new DomainObjectManagerAddRemoveListener();
        this._domainObjectSetListener = new DomainObjectSetAddRemoveListener();
        this._domainObjectChangedListener = new DomainObjectChangedListener();
        this._refreshEnabled = true;
        this._domainObjectManager = null;
        this._domainObjectType = null;
        this._domainObject = domainObject;
        this._component = component;
        this._referenceListName = referenceListName;
        List<DO> domainObjectsList = (List)domainObject.getReferenceList().get(referenceListName);
        Iterator var5 = domainObjectsList.iterator();

        while(var5.hasNext()) {
            DO item = (DO) var5.next();
            item.addListener(this._domainObjectChangedListener);
            this.getItems().add(item);
        }

        this.refreshAllItems();
        this._domainObject.addListener(this._domainObjectSetListener);

        component.addDetachListener(e -> {
            this._domainObject.removeListener(this._domainObjectSetListener);
            for (DomainObject item : new ArrayList<>(this.getItems())) {
                item.removeListener(this._domainObjectChangedListener);
            }
        });

        VaadinSession mySession = VaadinSession.getCurrent();
        if (mySession != null) {
            // Session-scoped (not service-scoped) listener. See the sibling
            // constructor for the memory-leak rationale.
            final Registration[] holder = new Registration[1];
            holder[0] = mySession.addSessionDestroyListener(e -> {
                this._domainObject.removeListener(this._domainObjectSetListener);
                if (holder[0] != null) {
                    holder[0].remove();
                    holder[0] = null;
                }
            });
        }
    }

    public DomainObjectListDataProvider(DomainObjectImpl domainObject, DomainObjectType type, Component component) {
        this(domainObject, type.toString(), component);
    }

    private void addItem(DO item) {
        item.addListener(this._domainObjectChangedListener);
        PacUI.access(this._component, () -> {
            this.getItems().add(item);
        }, true);
    }

    private void removeItem(DO item) {
        item.removeListener(this._domainObjectChangedListener);
        try {
            PacUI.access(this._component, () -> {
                this.getItems().remove(item);
            }, true);
        } catch (Exception e) {
            // UI session unavailable - remove from data provider anyway to keep backend in sync
            this.getItems().remove(item);
        }
    }

    private void refreshAllItems() {
        try {
            PacUI.access(this._component, this::refreshAll);
        } catch (Exception e) {
            // UI session unavailable - log but don't fail the entire refresh operation
        }
    }

    public boolean isRefreshEnabled() {
        return this._refreshEnabled;
    }

    public void setRefreshEnabled(boolean refreshEnabled) {
        this._refreshEnabled = refreshEnabled;
        if (this._refreshEnabled) {
            this.refreshAllItems();
        }

    }

    private class DomainObjectManagerAddRemoveListener implements DomainObjectManagerEventListener {
        private DomainObjectManagerAddRemoveListener() {
        }

        public void handle(DomainObjectManagerChangedEvent event) {
            if (DomainObjectListDataProvider.this._domainObjectType == null || event.getDomainObjectType().equals(DomainObjectListDataProvider.this._domainObjectType)) {
                DO item = (DO) event.getDomainObject();
                if (event.getEventType() == DomainObjectManagerChangedEvent.EVENT_DOMAINOBJECT_ADDED) {
                    DomainObjectListDataProvider.this.addItem(item);
                } else if (event.getEventType() == DomainObjectManagerChangedEvent.EVENT_DOMAINOBJECT_REMOVED) {
                    DomainObjectListDataProvider.this.removeItem(item);
                }

                if (DomainObjectListDataProvider.this._refreshEnabled) {
                    DomainObjectListDataProvider.this.refreshAllItems();
                }

            }
        }
    }

    public class DomainObjectSetAddRemoveListener implements DomainObjectEventListener {
        public DomainObjectSetAddRemoveListener() {
        }

        public void handle(final DomainObjectChangedEvent event) {
            if (event instanceof DomainObjectSetChangedEvent domainObjectSetEvent) {
                if (DomainObjectListDataProvider.this._referenceListName.equals(domainObjectSetEvent.getReferenceListName())) {
                    DO item = (DO) domainObjectSetEvent.getElement();
                    if (domainObjectSetEvent.getEventType() == DomainObjectSetChangedEvent.EVENT_ELEMENT_ADDED) {
                        DomainObjectListDataProvider.this.addItem(item);
                    } else if (domainObjectSetEvent.getEventType() == DomainObjectSetChangedEvent.EVENT_ELEMENT_REMOVED) {
                        DomainObjectListDataProvider.this.removeItem(item);
                    }

                    if (DomainObjectListDataProvider.this._refreshEnabled) {
                        DomainObjectListDataProvider.this.refreshAllItems();
                    }

                }
            }
        }
    }

    private class DomainObjectChangedListener implements DomainObjectEventListener {
        private DomainObjectChangedListener() {
        }

        public void handle(DomainObjectChangedEvent event) {
            if (event.getEventType() == DomainObjectChangedEvent.EVENT_UPDATED) {
                DO item = (DO) event.getSource();
                PacUI.access(DomainObjectListDataProvider.this._component, () -> {
                    DomainObjectListDataProvider.this.refreshItem(item);
                });
            }
        }
    }
}
