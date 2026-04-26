package net.xdclass.online_xdclass.message.comment;

import net.xdclass.online_xdclass.model.entity.Comment;
import net.xdclass.online_xdclass.vo.UserVO;
import org.jboss.marshalling.TraceInformation;

public class CommentPubMessage {

    private Comment comment;

    private UserVO userInfo;

    public CommentPubMessage() {

    }

    public CommentPubMessage(Comment comment, UserVO userInfo) {
        this.comment = comment;
        this.userInfo = userInfo;
    }

    public Comment getComment() {
        return comment;
    }

    public void setComment(Comment comment) {
        this.comment = comment;
    }

    public UserVO getUserInfo() {
        return userInfo;
    }

    public void setUserInfo(UserVO userInfo) {
        this.userInfo = userInfo;
    }
}
