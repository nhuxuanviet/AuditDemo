package com.company.auditdemo.view.user;

import com.company.auditdemo.entity.User;

import com.company.auditdemo.view.entitylogviewlite.EntityLogViewLite;
import com.company.auditdemo.view.extentitylog.ExtEntityLogView;
import com.company.auditdemo.view.main.MainView;
import com.vaadin.flow.router.Route;
import io.jmix.core.Metadata;
import io.jmix.core.entity.EntityValues;
import io.jmix.flowui.DialogWindows;
import io.jmix.flowui.Notifications;
import io.jmix.flowui.component.grid.DataGrid;
import io.jmix.flowui.kit.action.ActionPerformedEvent;
import io.jmix.flowui.kit.component.button.JmixButton;
import io.jmix.flowui.view.*;
import org.springframework.beans.factory.annotation.Autowired;

@Route(value = "users", layout = MainView.class)
@ViewController(id = "User.list")
@ViewDescriptor(path = "user-list-view.xml")
@LookupComponent("usersDataGrid")
@DialogMode(width = "64em")
public class UserListView extends StandardListView<User> {

    @ViewComponent
    private DataGrid<User> usersDataGrid;
    @ViewComponent
    private JmixButton showAuditButton;
    @Autowired
    private DialogWindows dialogWindows;
    @Autowired
    private Metadata metadata;
    @Autowired
    private Notifications notifications;

    @Subscribe
    public void onInit(InitEvent event) {
        // bật nút khi chọn đúng 1 bản ghi
        usersDataGrid.addSelectionListener(e ->
                showAuditButton.setEnabled(usersDataGrid.getSelectedItems().size() == 1)
        );
    }

    @Subscribe("usersDataGrid.showAuditAction")
    public void onShowAuditAction(ActionPerformedEvent event) {
        User selected = usersDataGrid.getSingleSelectedItem();
        if (selected == null) {
            notifications.create("Hãy chọn 1 bản ghi").show();
            return;
        }

        String entityName = metadata.getClass(User.class).getName();
        Object entityId = EntityValues.getId(selected);

        // Mở view Audit dạng dialog và truyền filter

        DialogWindow<EntityLogViewLite> dw = dialogWindows
                .view(this, EntityLogViewLite.class)
                .open(); // open() trả về DialogWindow

        // truyền tiêu chí lọc rồi load
        dw.getView().setFilterContext(entityName, entityId);
    }
}