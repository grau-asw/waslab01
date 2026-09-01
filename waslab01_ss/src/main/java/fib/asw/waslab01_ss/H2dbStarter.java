package fib.asw.waslab01_ss;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Enumeration;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class H2dbStarter implements ServletContextListener {


	public void contextInitialized(ServletContextEvent servletContextEvent) {
		try {
			Class.forName("org.h2.Driver");
			Connection conn = DriverManager.getConnection("jdbc:h2:~/fib/asw/waslab01;DB_CLOSE_ON_EXIT=FALSE", "sa", "");
			// The database contents will be stored in a file: $HOME/fib/asw/waslab01.mv.db

			DatabaseMetaData metaData = conn.getMetaData();
			ResultSet tables = metaData.getTables(null, null, "TWEETS", null);
			if (!tables.next()) {
				// The "tweets" table does not exist, so we initialize the database
				Statement stmt = conn.createStatement();
				stmt.execute("RUNSCRIPT FROM 'classpath:h2-config.sql'");
				stmt.close();
			}
			tables.close();

			servletContextEvent.getServletContext().setAttribute("connection", conn);
		}
		catch (Exception e) {
			e.printStackTrace();
		}
	}

	public void contextDestroyed(ServletContextEvent servletContextEvent) {
		Connection conn = (Connection) servletContextEvent.getServletContext().getAttribute("connection");
		if (conn != null) {
			try {
				// SHUTDOWN closes the database, so skip it if something already did.
				if (!conn.isClosed()) {
					try (Statement stat = conn.createStatement()) {
						stat.execute("SHUTDOWN");
					}
				}
				conn.close();
			} catch (SQLException e) {
				servletContextEvent.getServletContext().log("Error shutting down the H2 database", e);
			}
		}

		// Deregister any driver this web application loaded, otherwise DriverManager
		// keeps a reference to the webapp class loader and it leaks on every redeploy.
		Enumeration<Driver> drivers = DriverManager.getDrivers();
		while (drivers.hasMoreElements()) {
			Driver driver = drivers.nextElement();
			if (driver.getClass().getClassLoader() == getClass().getClassLoader()) {
				try {
					DriverManager.deregisterDriver(driver);
				} catch (SQLException e) {
					servletContextEvent.getServletContext().log("Could not deregister JDBC driver", e);
				}
			}
		}
	}

}