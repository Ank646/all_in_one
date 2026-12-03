package de.znt.services.restserver;

import de.znt.util.PropertyHelper;
import org.springframework.beans.factory.InitializingBean;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;

public class TiRestServerServiceImpl extends RestServerServiceImpl implements InitializingBean {

	private static final Log logger = LogFactory.getLog(TiRestServerServiceImpl.class);

	public TiRestServerServiceImpl(String name) {
		super(name, new ArrayList<>());
	}

	@Override
	public void afterPropertiesSet() throws Exception {
		List<RestServerSubject> subjects = loadSubjectsFromProperties();
		if (subjects.isEmpty()) {
			logger.warn("No RestServer subjects loaded from properties");
		}
		logger.info("Loaded " + subjects.size() + " RestServer subjects");
		setSubjectsReflection(subjects);
	}

	private List<RestServerSubject> loadSubjectsFromProperties() {
		List<RestServerSubject> subjects = new ArrayList<>();
		for (int i = 0; ; i++) {
			String path = PropertyHelper.getProperty("RestServer.Subject." + i + ".path", null);
			if (path == null || path.isEmpty()) {
				break;
			}
			String method = PropertyHelper.getProperty("RestServer.Subject." + i + ".method", null);
			RestServerSubject subject = new RestServerSubject(path, method != null ? mapMethod(method) : RestServerSubject.Method.GET);
			subjects.add(subject);
			logger.info("Loaded subject " + i + ": " + (method != null ? method : "GET") + " " + path);
		}
		return subjects;
	}

	private void setSubjectsReflection(List<RestServerSubject> subjects) {
		try {
			Method setSubjectsMethod = RestServerServiceImpl.class.getMethod("setSubjects", List.class);
			setSubjectsMethod.invoke(this, subjects);
		} catch (NoSuchMethodException e) {
			String[] fieldNames = {"subjects", "_subjects", "mSubjects", "subjectList"};
			for (String fieldName : fieldNames) {
				try {
					Field field = RestServerServiceImpl.class.getDeclaredField(fieldName);
					field.setAccessible(true);
					field.set(this, subjects);
					logger.info("Set subjects using field: " + fieldName);
					return;
				} catch (NoSuchFieldException ex) {
					// try next candidate
				} catch (IllegalAccessException ex) {
					// try next candidate
				}
			}
			logger.warn("Could not find method or field to set RestServer subjects");
		} catch (Exception e) {
			logger.error("ERROR setting RestServer subjects: " + e.getMessage(), e);
		}
	}

	private static RestServerSubject.Method mapMethod(String method) {
		if (method.trim().equalsIgnoreCase("GET")) {
			return RestServerSubject.Method.GET;
		} else if (method.trim().equalsIgnoreCase("POST")) {
			return RestServerSubject.Method.POST;
		} else if (method.trim().equalsIgnoreCase("PUT")) {
			return RestServerSubject.Method.PUT;
		} else if (method.trim().equalsIgnoreCase("DELETE")) {
			return RestServerSubject.Method.DELETE;
		} else if (method.trim().equalsIgnoreCase("OPTIONS")) {
			return RestServerSubject.Method.OPTIONS;
		}
		return RestServerSubject.Method.GET;
	}
}
