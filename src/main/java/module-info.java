module com.mhmd.gui_droneroutingproblem_pga {
    requires javafx.controls;
    requires javafx.fxml;


    opens com.mhmd.gui_droneroutingproblem_pga to javafx.fxml;
    exports com.mhmd.gui_droneroutingproblem_pga;
}