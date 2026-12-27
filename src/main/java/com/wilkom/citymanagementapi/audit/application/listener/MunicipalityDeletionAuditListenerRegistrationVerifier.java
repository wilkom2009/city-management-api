package com.wilkom.citymanagementapi.audit.application.listener;

import com.wilkom.citymanagementapi.municipality.domain.MunicipalityDeletedEvent;
import java.lang.reflect.Method;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class MunicipalityDeletionAuditListenerRegistrationVerifier
		implements SmartInitializingSingleton {

	private final ObjectProvider<MunicipalityDeletedEventListener> listenerProvider;

	@Override
	public void afterSingletonsInstantiated() {
		MunicipalityDeletedEventListener listener = listenerProvider.getIfAvailable();
		if (listener == null) {
			throw new IllegalStateException(
					"Mandatory municipality deletion audit listener is not registered");
		}

		verifyListenerMethod(MunicipalityDeletedEventListener.class);
	}

	static void verifyListenerMethod(Class<?> listenerType) {
		if (listenerType.isAnnotationPresent(Async.class)) {
			throw new IllegalStateException(
					"Mandatory municipality deletion audit listener must execute synchronously");
		}

		Method method = listenerMethod(listenerType);
		if (method.isAnnotationPresent(Async.class)) {
			throw new IllegalStateException(
					"Mandatory municipality deletion audit listener must execute synchronously");
		}

		TransactionalEventListener annotation =
				method.getAnnotation(TransactionalEventListener.class);
		if (annotation == null || annotation.phase() != TransactionPhase.BEFORE_COMMIT) {
			throw new IllegalStateException(
					"Mandatory municipality deletion audit listener must run BEFORE_COMMIT");
		}
		if (!annotation.condition().isBlank()) {
			throw new IllegalStateException(
					"Mandatory municipality deletion audit listener must not define a condition");
		}
	}

	private static Method listenerMethod(Class<?> listenerType) {
		try {
			return listenerType.getDeclaredMethod(
					"onMunicipalityDeleted", MunicipalityDeletedEvent.class);
		} catch (NoSuchMethodException exception) {
			throw new IllegalStateException(
					"Mandatory municipality deletion audit listener method is missing",
					exception);
		}
	}
}
