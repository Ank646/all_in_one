package de.znt.pac.uiflow.pages;

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.AnchorTarget;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import de.znt.discretemfg.domainobject.job.TiProcessJob;
import de.znt.discretemfg.domainobject.material.TIDocumentSet;
import de.znt.discretemfg.domainobject.material.TiContainer;
import de.znt.pac.deo.annotations.DeoCategory;
import de.znt.pac.deo.annotations.DeoProvider;
import de.znt.pac.resources.i18n.PacAllI18n;
import de.znt.pac.uiflow.components.layout.FlexBoxLayout;
import de.znt.pac.uiflow.components.layout.TiViewFrame;
import de.znt.ti.scenario.TiScenario;

@DeoProvider(id = TiDocumentSetPage.DEO_TRIGGER_PROVIDER, icon = TiScenario.ICON_SCENARIO, sortSequence = TiScenario.SORT_SEQUENCE,
        categories = {@DeoCategory(id = TiDocumentSetPage.DEO_TRIGGER_CATEGORY, sortSequence = 6)
        })
public class TiDocumentSetPage
    extends TiViewFrame implements TiPageSessionCleanupMixin {
    public static final  String DEO_TRIGGER_PROVIDER               = "GUI";
    public static final  String DEO_TRIGGER_CATEGORY               = "DocumentSet";

    private final TiProcessJob _job;
    private final TiContainer  _container;
    private final        String CLASS_NAME                    = "document-set";
    private FlexBoxLayout mainLayout;

    private Grid<TIDocumentSet> grid;
    public TiDocumentSetPage(TiProcessJob job, TiContainer container)
    {
        _job = job;
        _container = container;
        setId(CLASS_NAME);
        setViewContent(createContent());
        //registerActionListener();
    }

    private FlexBoxLayout createContent()
    {
        mainLayout = new FlexBoxLayout();

        VerticalLayout layout = new VerticalLayout();
        layout.setPadding(false);

        grid = new Grid<>();
        grid.addThemeVariants(GridVariant.LUMO_COMPACT);
        grid.setWidthFull();

        grid.addComponentColumn(source -> {
            Icon icon = VaadinIcon.LINK.create();
            Anchor link;
            link = new Anchor(source.getIdentifier(),source.getId(), AnchorTarget.BLANK);

            FlexBoxLayout colLayout = new FlexBoxLayout();
            colLayout.add(icon,link);
            return colLayout;
        });

        grid.setItems(_container.getDocumentSet());

        layout.setHeightFull();
        layout.add(grid);

        mainLayout.add(layout);
        return mainLayout;
    }

    public static TiDocumentSetPage createTiDocumentSetPage(TiProcessJob job, TiContainer container)
    {
        return new TiDocumentSetPage(job, container);
    }

    @Override
    public String getTabLabelText() {
        return PacAllI18n.localize(TiDocumentSetPage.class, "TiDocumentSetPage.DocumentSet.label");
    }

    @Override
    protected void onAttach(com.vaadin.flow.component.AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        registerSessionCleanup(attachEvent, this);
    }
}
