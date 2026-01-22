package ro.ase.acs;

import java.io.IOException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import jakarta.websocket.OnClose;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.ServerEndpoint;

@ServerEndpoint("/ws/notifications")
public class NotificationWebSocket {
	private static final Set<Session> sessions = Collections.synchronizedSet(new HashSet<>());
	
	@OnOpen
	public void onOpen(Session session) {
		sessions.add(session);
		System.out.println("Websocket opened: "+session.toString());
	}
	
	@OnClose
	public void onClose(Session session) {
		sessions.remove(session);
		System.out.println("Websocket session with id " + session.getId() + "closed.");
	}
	
	@OnMessage
	public void onMessage(String message, Session session) {
		System.out.printf("\n[Session %s]: %s",session.getId(),message);
	}
	
	public static void notifyJobDone(String jobId, String downloadUrl) {
		synchronized (sessions) {
			sessions.forEach(s->{
				try {
					System.out.println("[Sending notification for job id]: "+jobId);
					s.getBasicRemote().sendText(String.format("""
							{
								"jobId": "%s",
								"downloadUrl": "%s"
							}
							""",
							jobId,downloadUrl));
				} catch(IOException e) {
					e.printStackTrace();
				}
			});
		}
	}
}
