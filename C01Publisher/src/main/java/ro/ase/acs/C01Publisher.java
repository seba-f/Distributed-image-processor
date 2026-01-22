package ro.ase.acs;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.stream.Collectors;

import jakarta.annotation.Resource;
import jakarta.jms.*;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;

/**
 * Servlet implementation class C01Publisher
 */
@WebServlet("/publish")
public class C01Publisher extends HttpServlet {
	private static final long serialVersionUID = 1L;
       
    @Resource(name="jms/uploadQueue")
		private Queue uploadQueue;
    
    public static Properties getProp() {
    	Properties props=new Properties();
    	props.setProperty(Context.INITIAL_CONTEXT_FACTORY,"org.apache.activemq.jndi.ActiveMQInitialContextFactory");
    	//UNCOMMENT WHEN MOVING TO CONTAINER
    	//props.setProperty(Context.PROVIDER_URL, "tcp://c02:61616");
    	return props;
    }
    
    @Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		String messageJson = null;
		try(BufferedReader br=req.getReader()){
			messageJson = br.lines().collect(Collectors.joining());
			
			System.out.println("Read message");
			
			
		} catch (IOException e) {
			e.printStackTrace();
		}

		byte[] messageBytes=messageJson.getBytes(StandardCharsets.UTF_8);
		
		try {
			//jndi lookup
			InitialContext context=new InitialContext(getProp());
			ConnectionFactory connectionFactory= (ConnectionFactory) context.lookup("ConnectionFactory");
			
			Connection connection=connectionFactory.createConnection();
			
			//session
			Session session=connection.createSession(false,Session.AUTO_ACKNOWLEDGE);
			
			//producer
			MessageProducer producer=session.createProducer(uploadQueue);
			
			//read and publish
			BytesMessage message=session.createBytesMessage();
			message.writeBytes(messageBytes);
			producer.send(message);
			System.out.println("Successfully published");
			
			session.close();
			connection.close();
			context.close();
		} catch (NamingException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (JMSException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		resp.setStatus(HttpServletResponse.SC_ACCEPTED);
        resp.setContentType("text/plain");
        resp.getWriter().write("Publisher received message: "+ messageJson);
	}
    
    

}
