package com.dostoevsky.library.config;

import com.dostoevsky.library.filter.ApiFilter;
import com.dostoevsky.library.servlet.AuthServlet;
import com.dostoevsky.library.servlet.AuthorServlet;
import com.dostoevsky.library.servlet.BookServlet;
import com.dostoevsky.library.servlet.CopyServlet;
import com.dostoevsky.library.servlet.CoverServlet;
import com.dostoevsky.library.servlet.HallServlet;
import com.dostoevsky.library.servlet.LoanServlet;
import com.dostoevsky.library.servlet.ReaderServlet;
import com.dostoevsky.library.servlet.StaticServlet;
import com.dostoevsky.library.servlet.StatsServlet;
import jakarta.servlet.Servlet;
import org.apache.catalina.Context;
import org.apache.catalina.startup.Tomcat;
import org.apache.tomcat.util.descriptor.web.FilterDef;
import org.apache.tomcat.util.descriptor.web.FilterMap;

/**
 * Регистрация фильтра и сервлетов в контейнере.
 *
 * <p>В обычном Tomcat то же самое делается аннотациями {@code @WebServlet}
 * или файлом {@code web.xml}. Здесь сервлеты регистрируются программно —
 * зато видно в одном месте, какие адреса обслуживает сервер.</p>
 */
public final class WebConfig {

    private WebConfig() {
    }

    public static void register(Tomcat tomcat, Context context, SessionService sessions) {
        registerFilter(context, "apiFilter", new ApiFilter(sessions));

        register(tomcat, context, "authServlet", new AuthServlet(sessions), "/api/auth/*");
        register(tomcat, context, "bookServlet", new BookServlet(), "/api/books/*");
        register(tomcat, context, "authorServlet", new AuthorServlet(), "/api/authors");
        register(tomcat, context, "copyServlet", new CopyServlet(), "/api/copies/*");
        register(tomcat, context, "readerServlet", new ReaderServlet(), "/api/readers/*");
        register(tomcat, context, "hallServlet", new HallServlet(), "/api/halls/*");
        register(tomcat, context, "loanServlet", new LoanServlet(), "/api/loans/*");
        register(tomcat, context, "statsServlet", new StatsServlet(), "/api/stats");
        register(tomcat, context, "coverServlet", new CoverServlet(), "/api/covers/*");

        // Сайт: отдаётся тем же сервером, что и API (см. StaticServlet).
        // Шаблон "/" — самый общий, поэтому проверяется последним.
        register(tomcat, context, "staticServlet", new StaticServlet(), "/");
    }

    private static void register(Tomcat tomcat, Context context, String name,
                                 Servlet servlet, String pattern) {
        Tomcat.addServlet(context, name, servlet);
        context.addServletMappingDecoded(pattern, name, true);
    }

    private static void registerFilter(Context context, String name, ApiFilter filter) {
        FilterDef definition = new FilterDef();
        definition.setFilterName(name);
        definition.setFilter(filter);
        context.addFilterDef(definition);

        FilterMap mapping = new FilterMap();
        mapping.setFilterName(name);
        // фильтр нужен только для API: страницы сайта и картинки доступны без входа
        mapping.addURLPattern("/api/*");
        context.addFilterMap(mapping);
    }
}
