module kg.ecla.debttracker {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;                                  // JDBC API
    requires org.xerial.sqlitejdbc;                     // SQLite driver
    requires java.logging;                              // app.log

    opens kg.ecla.debttracker.controller to javafx.fxml;  // FXML injects @FXML fields
    opens kg.ecla.debttracker.model to javafx.base;       // TableView reads getters

    exports kg.ecla.debttracker;
}
