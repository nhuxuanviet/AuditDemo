package com.company.auditdemo.audit.view.entitylogviewlite;

import com.company.auditdemo.audit.entity.ExtAuditLogItem;
import com.company.auditdemo.audit.view.main.MainView;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.data.selection.SelectionEvent;
import com.vaadin.flow.router.Route;
import io.jmix.audit.entity.EntityLogAttr;
import io.jmix.flowui.kit.component.button.JmixButton;
import io.jmix.flowui.model.CollectionContainer;
import io.jmix.flowui.model.CollectionLoader;
import io.jmix.flowui.view.*;
import java.sql.Date;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

@Route(value = "entity-log-view-lite", layout = MainView.class)
@ViewController(id = "EntityLogViewLite")
@ViewDescriptor(path = "entity-log-view-lite.xml")
@DialogMode(width = "80em", height = "45em")
public class EntityLogViewLite extends StandardView {

    @ViewComponent
    private CollectionLoader<ExtAuditLogItem> entityLogDl;
    @ViewComponent
    private DatePicker fromDateField;
    @ViewComponent
    private DatePicker tillDateField;
    @ViewComponent
    private CollectionContainer<EntityLogAttr> entityLogAttrDc;

    private String entityName;
    private Object entityId;

    // Gọi từ màn Users để truyền ngữ cảnh
    public void setFilterContext(String entityName, Object entityId) {
        this.entityName = entityName;
        this.entityId = entityId;

        // mặc định 7 ngày gần nhất
        LocalDate today = LocalDate.now();
        fromDateField.setValue(today.minusDays(7));
        tillDateField.setValue(today);

        reload();
    }

    @Subscribe("searchBtn")
    public void onSearchBtnClick(ClickEvent<JmixButton> event) {
        reload();
    }

    // Thêm event handler cho việc select bản ghi
    @Subscribe("entityLogTable")
    protected void onEntityLogTableSelect(SelectionEvent<Grid<ExtAuditLogItem>, ExtAuditLogItem> event) {
        ExtAuditLogItem selectedItem = event.getFirstSelectedItem().orElse(null);
        if (selectedItem != null) {
            entityLogAttrDc.setItems(selectedItem.getAttributes());
        } else {
            entityLogAttrDc.setItems(null);
        }
    }

    private void reload() {
        // Set tất cả parameters, những cái không dùng set null
        entityLogDl.setParameter("entityName", entityName);

        if (entityId instanceof UUID u) {
            entityLogDl.setParameter("entityId", u);
            entityLogDl.setParameter("longEntityId", null);
            entityLogDl.setParameter("intEntityId", null);
            entityLogDl.setParameter("stringEntityId", null);
        } else if (entityId instanceof Long l) {
            entityLogDl.setParameter("entityId", null);
            entityLogDl.setParameter("longEntityId", l);
            entityLogDl.setParameter("intEntityId", null);
            entityLogDl.setParameter("stringEntityId", null);
        } else if (entityId instanceof Integer i) {
            entityLogDl.setParameter("entityId", null);
            entityLogDl.setParameter("longEntityId", null);
            entityLogDl.setParameter("intEntityId", i);
            entityLogDl.setParameter("stringEntityId", null);
        } else if (entityId instanceof String s) {
            entityLogDl.setParameter("entityId", null);
            entityLogDl.setParameter("longEntityId", null);
            entityLogDl.setParameter("intEntityId", null);
            entityLogDl.setParameter("stringEntityId", s);
        } else {
            entityLogDl.setParameter("entityId", null);
            entityLogDl.setParameter("longEntityId", null);
            entityLogDl.setParameter("intEntityId", null);
            entityLogDl.setParameter("stringEntityId", null);
        }

        LocalDate from = Optional.ofNullable(fromDateField.getValue())
                .orElse(LocalDate.now().minusDays(7));
        LocalDate till = Optional.ofNullable(tillDateField.getValue())
                .orElse(LocalDate.now());

        entityLogDl.setParameter("fromDate",
                Date.from(from.atStartOfDay().atZone(ZoneId.systemDefault()).toInstant()));
        entityLogDl.setParameter("tillDate",
                Date.from(till.plusDays(1).atStartOfDay().minusNanos(1).atZone(ZoneId.systemDefault()).toInstant()));

        entityLogDl.load();
    }
}