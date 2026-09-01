package fib.asw.waslab01_ss;


import java.sql.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TweetDAO {
	// Column widths from h2-config.sql. Tweets are stored HTML-escaped, and escaping
	// expands the text (a single ' becomes the 5 characters &#39;), so these limits
	// have to be checked against the escaped form, not the text as typed.
	private static final int MAX_AUTHOR_LENGTH = 80;
	private static final int MAX_TEXT_LENGTH = 800;

	private final Connection conn;
	
	public TweetDAO(Connection dbcon) {
		conn = dbcon;
	}

	public List<Tweet> getAllTweets() {
		List<Tweet> tweets = new ArrayList<>();
		try {
			Statement stmt = conn.createStatement();
			ResultSet rs = stmt.executeQuery("SELECT * FROM tweets ORDER BY twtime DESC");
			while (rs.next()) {
				Tweet tweet = new Tweet();
				tweet.setTwid(rs.getLong("twid"));
				tweet.setAuthor(rs.getString("twauthor"));
				tweet.setText(rs.getString("twtext"));
				tweet.setCreated_at(rs.getTimestamp("twtime"));
				tweets.add(tweet);
			}
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
		return tweets;
	}

	public long insertTweet(String author, String text) throws SQLException
	// returns the id (long) of the newly created tweed, if successful.
	{
		long twid = -1;
		if (text != null && !text.equals(""))
		{
			if (author == null || author.equals("")) author ="Anonymous";
			// Tweets are escaped here, on the way in, so that WoTServlet can write them
			// straight into the page. Anything reaching the TWEETS table by another route
			// (the seed script, a direct SQL insert) is NOT escaped by this.
			String escapedAuthor = escapeHtml(author);
			String escapedText = escapeHtml(text);
			if (escapedAuthor.length() > MAX_AUTHOR_LENGTH || escapedText.length() > MAX_TEXT_LENGTH) {
				return -1;
			}
			String insert = "insert into tweets(twAUTHOR, twTEXT) values (?, ?)";
			PreparedStatement pst = conn.prepareStatement(insert, PreparedStatement.RETURN_GENERATED_KEYS);
			pst.setString(1, escapedAuthor);
			pst.setString(2, escapedText);
			pst.executeUpdate();
			ResultSet rs = pst.getGeneratedKeys();
			if (rs != null && rs.next()) {
				twid = rs.getLong(1);
				rs.close();
			}
			pst.close();
		}
		return twid;
	}

	public boolean deleteTweet(int id) {
		int dts = 0;
		String delete = "delete from tweets where twID = "+id;
		try {
			Statement stmt = conn.createStatement();
			dts = stmt.executeUpdate(delete);
			stmt.close();
		}
		catch (SQLException ex) {
			System.err.println(Arrays.toString(ex.getStackTrace()));
		}
		return dts > 0;
	}

	// Escapes text for HTML character data. The & replacement must run first, otherwise
	// it would escape the ampersands introduced by the later replacements.
	private static String escapeHtml(String s) {
		return s.replace("&", "&amp;")
				.replace("<", "&lt;")
				.replace(">", "&gt;")
				.replace("\"", "&quot;")
				.replace("'", "&#39;");
	}

}
