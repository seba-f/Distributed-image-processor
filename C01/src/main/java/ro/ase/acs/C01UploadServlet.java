package ro.ase.acs;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Base64;

/**
 * Servlet implementation class C01UploadServlet
 */
@WebServlet("/api/upload")
@MultipartConfig(
		fileSizeThreshold = 5*1024*1024,
		maxFileSize=50*1024*1024,
		maxRequestSize = 100*1024*1024)
public class C01UploadServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;
	
	private void forwardToPublisher(String jobId, int zoomFactor, byte[] imageBytes) {
		try {
			
			String body=String.format("""
                {
                    "jobId": "%s",
                    "zoomFactor": %d,
                    "imageBytes": "%s"
                }
                """, jobId, zoomFactor, Base64.getEncoder().encode(imageBytes));
			
			HttpClient client=HttpClient.newHttpClient();
			
			HttpRequest request= HttpRequest.newBuilder()
					.uri(URI.create("http://localhost:8081/C01Publisher/publish"))
					.header("Content-Type", "application/json")
					.POST(HttpRequest.BodyPublishers.ofString(body))
					.build();
			HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
			System.out.println(response);
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}
       
	@Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

		//job id
		String jobId=req.getParameter("jobId");
		
		//zoom factor
		int zoomFactor=Integer.parseInt(req.getParameter("zoom"));
		
		//file extraction
		Part imagePart=req.getPart("image");
		byte[] imageBytes=imagePart.getInputStream().readAllBytes();
		
		//debug printing
		System.out.println("Job ID: "+jobId+"\nZoom Factor: "+zoomFactor);
		
		//forward to publisher
		forwardToPublisher(jobId,zoomFactor,imageBytes);
		
		//response begin
        resp.setStatus(HttpServletResponse.SC_ACCEPTED);
        resp.setContentType("text/plain");

        
        //mock notification
        //will actually go in an endpoint exposed to c06
        //NotificationWebSocket.notifyJobDone(jobId, "FAKE URL");
        
        
        resp.getWriter().write("Received jobId "+jobId+" with zoom factor "+zoomFactor);
    }

}
