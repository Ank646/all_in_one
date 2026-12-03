package de.znt.discretemfg.domainobject.material;

import de.znt.pac.domainobject.DomainObjectImpl;
import de.znt.pac.domainobject.DomainObjectType;
import de.znt.pac.domainobject.filter.FilterDomainObject;
import de.znt.pac.domainobject.filter.FilterDomainObjectsSelectAll;

import java.util.List;

public class TiSubRecipe extends DomainObjectImpl {
    public static final DomainObjectType TYPE = new DomainObjectType("SubRecipe");
    private static String ATTR_LOGICAL_ID = "SubEquipmentLogicalID";
    private static String ATTR_RECIPE_SEQ = "RecipeSequence";

    public TiSubRecipe()
    {
        super();
    }

    public TiSubRecipe(String id) {
        super(id, TYPE);
    }

    public String getLogicalId()
    {
        return getPropertyContainer().getString(ATTR_LOGICAL_ID, "");
    }

    public void setLogicalId(String logicalId)
    {
        getPropertyContainer().setString(ATTR_LOGICAL_ID, logicalId);
    }

    public String getRecipeSeq()
    {
        return getPropertyContainer().getString(ATTR_RECIPE_SEQ, "");
    }

    public void setRecipeSeq(String recipeSeq)
    {
        getPropertyContainer().setString(ATTR_RECIPE_SEQ, recipeSeq);
    }

    public List<TiSubRecipe> getSubRecipes(FilterDomainObject<TiSubRecipe> filter)
    {
        return getAll(filter, TiSubRecipe.TYPE);
    }

    public List<TiSubRecipe> getSubRecipes()
    {
        return getSubRecipes(new FilterDomainObjectsSelectAll<TiSubRecipe>());
    }

}
