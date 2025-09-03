package com.company.auditdemo.view.entityhistory;


import com.company.auditdemo.entity.ExtAuditLogItem;
import com.company.auditdemo.view.main.MainView;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.router.Route;
import io.jmix.auditflowui.view.entitylog.EntityLogView;
import io.jmix.flowui.model.CollectionLoader;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;

@Route(value = "EntityHistoryView", layout = MainView.class)
@ViewController(id = "EntityHistoryView")
@ViewDescriptor(path = "EntityHistoryView.xml")
public class EntityHistoryView extends EntityLogView {

    @ViewComponent
    private CollectionLoader<ExtAuditLogItem> entityLogDl;
    @ViewComponent
    private ComboBox<String> filterEntityNameField; // id="filterEntityNameField" trong XML

    public void setFilterByEntity(String entityName, Object id) {
        // set entity name
        entityLogDl.setParameter("entityName", entityName);
        if (filterEntityNameField != null) {
            filterEntityNameField.setValue(entityName);
        }

        // map tham số id theo kiểu
        if (id instanceof java.util.UUID uuid) {
            entityLogDl.setParameter("entityId", uuid);
        } else if (id instanceof Long l) {
            entityLogDl.setParameter("longEntityId", l);
        } else if (id instanceof Integer i) {
            entityLogDl.setParameter("intEntityId", i);
        } else if (id instanceof String s) {
            entityLogDl.setParameter("stringEntityId", s);
        }
        // load dữ liệu
        entityLogDl.load();
    }
}