package ui;

import models.User;
import models.UserProfile;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

// modal registration shell that paints custom chrome collects name and chronotype then saves through user profile when launch is pressed
public class UserSetupDialog extends JDialog {

    // rgb anchors shared by nested painters for dark layout
    private static final Color BG_DEEP      = new Color(8,   10,  18);
    private static final Color BG_CARD      = new Color(16,  20,  34);
    private static final Color BG_FIELD     = new Color(22,  28,  48);
    private static final Color BORDER_DIM   = new Color(40,  55, 100);
    private static final Color BORDER_FOCUS = new Color(90, 160, 255);
    private static final Color TEXT_PRIMARY = new Color(225, 232, 255);
    private static final Color TEXT_DIM     = new Color(110, 128, 170);
    private static final Color TEXT_LABEL   = new Color(160, 178, 215);
    private static final Color ACCENT_BLUE  = new Color(90,  160, 255);
    private static final Color ACCENT_GOLD  = new Color(255, 200,  55);
    private static final Color ACCENT_GREEN = new Color(45,  215, 130);
    private static final Color ACCENT_RED   = new Color(255,  75,  75);
    private static final Color ACCENT_PURPLE= new Color(160, 100, 255);

    // font tokens reused by nested components
    private static final Font F_LOGO   = new Font("Segoe UI Black", Font.BOLD,  26);
    private static final Font F_SUB    = new Font("Segoe UI",       Font.PLAIN, 12);
    private static final Font F_LABEL  = new Font("Segoe UI",       Font.PLAIN, 10);
    private static final Font F_BODY   = new Font("Segoe UI",       Font.PLAIN, 14);
    private static final Font F_BTN    = new Font("Segoe UI",       Font.BOLD,  14);

    // widgets created during build plus profile dependency injected from caller
    private AnimatedTextField nameField;
    private ChronoTypeCard    earlyBirdCard;
    private ChronoTypeCard    nightOwlCard;
    private JLabel            errorLabel;
    private User              createdUser;
    private final UserProfile userProfile;

    // configures undecorated rounded dialog then calls build ui before sizing and centering on owner frame
    public UserSetupDialog(Frame owner, UserProfile userProfile) {
        super(owner, "Welcome to Chronos", true);
        this.userProfile = userProfile;
        buildUI();
        setSize(500, 620);
        setResizable(false);
        setLocationRelativeTo(owner);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setUndecorated(true);
        try {
            setShape(new RoundRectangle2D.Double(0, 0, 500, 620, 20, 20));
        } catch (Exception ignored) {}
    }

    // returns the user instance produced by submit or null when user cancelled
    public User getCreatedUser() { return createdUser; }

    // stacks accent header form and launch control on a particle background with spacing constants inline in the layout code
    private void buildUI() {
        ParticlePanel root = new ParticlePanel();
        root.setLayout(new BorderLayout());
        root.setBorder(new EmptyBorder(40, 44, 36, 44));

        // thin horizontal gradient strip across the top edge for visual separation from window shadow
        JPanel accentLine = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(
                    0, 0, new Color(90, 160, 255, 0),
                    getWidth() / 2f, 0, ACCENT_BLUE,
                    true
                );
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, getWidth(), 3, 3, 3);
                g2.dispose();
            }
        };
        accentLine.setOpaque(false);
        accentLine.setPreferredSize(new Dimension(0, 3));

        // brand title stack with emoji wordmark divider line and short instructions centered in a column box
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(18, 0, 0, 0));

        JLabel bolt = new JLabel("\u26A1", SwingConstants.CENTER);
        bolt.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 36));
        bolt.setForeground(ACCENT_GOLD);
        bolt.setAlignmentX(CENTER_ALIGNMENT);

        JLabel title = new JLabel("CHRONOS", SwingConstants.CENTER);
        title.setFont(F_LOGO);
        title.setForeground(TEXT_PRIMARY);
        title.setAlignmentX(CENTER_ALIGNMENT);
        title.setBorder(new EmptyBorder(6, 0, 0, 0));

        JLabel tagline = new JLabel("Brain Energy Management System", SwingConstants.CENTER);
        tagline.setFont(F_SUB);
        tagline.setForeground(TEXT_DIM);
        tagline.setAlignmentX(CENTER_ALIGNMENT);
        tagline.setBorder(new EmptyBorder(4, 0, 0, 0));

        JLabel sep = new JLabel("\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500\u2500", SwingConstants.CENTER);
        sep.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        sep.setForeground(new Color(40, 55, 100));
        sep.setAlignmentX(CENTER_ALIGNMENT);
        sep.setBorder(new EmptyBorder(16, 0, 0, 0));

        JLabel welcome = new JLabel("Set up your profile to begin", SwingConstants.CENTER);
        welcome.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        welcome.setForeground(TEXT_LABEL);
        welcome.setAlignmentX(CENTER_ALIGNMENT);
        welcome.setBorder(new EmptyBorder(6, 0, 0, 0));

        header.add(bolt);
        header.add(title);
        header.add(tagline);
        header.add(sep);
        header.add(welcome);

        // name field chronotype helper text and two selectable cards followed by error line and launch button
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);
        form.setBorder(new EmptyBorder(28, 0, 0, 0));

        form.add(fieldLabel("YOUR NAME"));
        form.add(Box.createVerticalStrut(8));
        nameField = new AnimatedTextField("e.g. Zainab");
        nameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        nameField.setAlignmentX(LEFT_ALIGNMENT);
        form.add(nameField);
        form.add(Box.createVerticalStrut(26));

        form.add(fieldLabel("YOUR CHRONOTYPE"));
        form.add(Box.createVerticalStrut(4));
        JLabel chronoSub = new JLabel("When is your brain at peak performance?");
        chronoSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        chronoSub.setForeground(TEXT_DIM);
        form.add(chronoSub);
        form.add(Box.createVerticalStrut(12));

        JPanel cards = new JPanel(new GridLayout(1, 2, 12, 0));
        cards.setOpaque(false);
        cards.setAlignmentX(LEFT_ALIGNMENT);
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 115));

        earlyBirdCard = new ChronoTypeCard(
            "\uD83C\uDF05", "Early Bird",
            "Peak focus in the morning",
            "100% starting energy",
            ACCENT_GOLD, true
        );
        nightOwlCard = new ChronoTypeCard(
            "\uD83C\uDF19", "Night Owl",
            "Energy builds through the day",
            "70% starting energy",
            ACCENT_PURPLE, false
        );

        earlyBirdCard.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                earlyBirdCard.setSelected(true);
                nightOwlCard.setSelected(false);
            }
        });
        nightOwlCard.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                nightOwlCard.setSelected(true);
                earlyBirdCard.setSelected(false);
            }
        });

        cards.add(earlyBirdCard);
        cards.add(nightOwlCard);
        form.add(cards);
        form.add(Box.createVerticalStrut(10));

        errorLabel = new JLabel(" ");
        errorLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        errorLabel.setForeground(ACCENT_RED);
        form.add(errorLabel);
        form.add(Box.createVerticalStrut(20));

        GlowButton startBtn = new GlowButton("\u26A1  Launch Chronos", ACCENT_BLUE);
        startBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        startBtn.setAlignmentX(LEFT_ALIGNMENT);
        startBtn.addActionListener(e -> handleSubmit());
        form.add(startBtn);

        // wires north accent center stack and hooks enter key on name field to same submit path as button
        root.add(accentLine, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.add(header, BorderLayout.NORTH);
        center.add(form,   BorderLayout.CENTER);
        root.add(center, BorderLayout.CENTER);

        setContentPane(root);
        nameField.getTextField().addActionListener(e -> handleSubmit());
    }

    private JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 10));
        l.setForeground(new Color(80, 110, 175));
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private void handleSubmit() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            errorLabel.setText("\u26A0  Please enter your name.");
            nameField.flashError();
            return;
        }
        if (name.length() < 2) {
            errorLabel.setText("\u26A0  Name must be at least 2 characters.");
            nameField.flashError();
            return;
        }
        errorLabel.setText(" ");
        String chronotype = earlyBirdCard.isSelected() ? "EARLY_BIRD" : "NIGHT_OWL";
        String userId     = "u" + UUID.randomUUID().toString().substring(0, 6);
        createdUser = new User(userId, name, chronotype);
        userProfile.save(createdUser);
        dispose();
    }

    // full window particle canvas that animates softly behind the form card
    private static class ParticlePanel extends JPanel {
        private static final int   N     = 28;
        private static final float SPEED = 0.25f;
        private final float[] px, py, vx, vy, sz, al;
        private final Color[] clr;
        private final Timer timer;

        ParticlePanel() {
            px=new float[N]; py=new float[N]; vx=new float[N]; vy=new float[N];
            sz=new float[N]; al=new float[N]; clr=new Color[N];
            Random rng = new Random();
            Color[] pal = {ACCENT_BLUE, ACCENT_GOLD, ACCENT_GREEN, ACCENT_PURPLE};
            for (int i=0;i<N;i++) {
                px[i]=rng.nextFloat()*500; py[i]=rng.nextFloat()*620;
                vx[i]=(rng.nextFloat()-0.5f)*SPEED; vy[i]=(rng.nextFloat()-0.5f)*SPEED;
                sz[i]=2+rng.nextFloat()*4; al[i]=0.06f+rng.nextFloat()*0.10f;
                clr[i]=pal[rng.nextInt(pal.length)];
            }
            timer = new Timer(30, e -> {
                for (int i=0;i<N;i++) {
                    px[i]+=vx[i]; py[i]+=vy[i];
                    if(px[i]<0||px[i]>500) vx[i]=-vx[i];
                    if(py[i]<0||py[i]>620) vy[i]=-vy[i];
                }
                repaint();
            });
            timer.start();
            setOpaque(true);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2=(Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(BG_DEEP);
            g2.fillRect(0,0,getWidth(),getHeight());
            // soft radial wash centered slightly above middle to lift the dark base
            float cx=getWidth()/2f, cy=getHeight()/2.5f;
            for (int r=280;r>0;r-=14) {
                int a=(int)(2.5f*(1f-r/280f));
                g2.setColor(new Color(ACCENT_BLUE.getRed(),ACCENT_BLUE.getGreen(),ACCENT_BLUE.getBlue(),a));
                g2.fillOval((int)(cx-r),(int)(cy-r),r*2,r*2);
            }
            // rounded rectangle card area where form content sits above moving dots
            g2.setColor(BG_CARD);
            g2.fillRoundRect(20,20,getWidth()-40,getHeight()-40,18,18);
            g2.setColor(BORDER_DIM);
            g2.setStroke(new BasicStroke(1.0f));
            g2.drawRoundRect(20,20,getWidth()-41,getHeight()-41,18,18);
            // draws each drifting dot with its own alpha and diameter for depth
            for (int i=0;i<N;i++) {
                Color c=clr[i];
                g2.setColor(new Color(c.getRed(),c.getGreen(),c.getBlue(),(int)(al[i]*255)));
                float s=sz[i];
                g2.fillOval((int)(px[i]-s/2),(int)(py[i]-s/2),(int)s,(int)s);
            }
            g2.dispose();
        }

        @Override public void removeNotify() { super.removeNotify(); timer.stop(); }
    }

    // text field wrapper that animates border color on focus and shakes horizontally on validation failure
    private static class AnimatedTextField extends JPanel {
        private final JTextField field;
        private final String placeholder;
        private float focusProgress = 0f;
        private boolean errorState = false;
        private final Timer focusTimer;

        AnimatedTextField(String placeholder) {
            this.placeholder = placeholder;
            setLayout(new BorderLayout());
            setOpaque(false);
            setPreferredSize(new Dimension(0, 50));

            field = new JTextField();
            field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            field.setForeground(TEXT_DIM);
            field.setCaretColor(ACCENT_BLUE);
            field.setOpaque(false);
            field.setBorder(new EmptyBorder(8, 16, 8, 16));
            field.setText(placeholder);

            field.addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) {
                    if (field.getText().equals(placeholder)) {
                        field.setText("");
                        field.setForeground(TEXT_PRIMARY);
                    }
                    errorState = false;
                    animateFocus(true);
                }
                @Override public void focusLost(FocusEvent e) {
                    if (field.getText().trim().isEmpty()) {
                        field.setText(placeholder);
                        field.setForeground(TEXT_DIM);
                    }
                    animateFocus(false);
                }
            });

            focusTimer = new Timer(16, null);
            add(field, BorderLayout.CENTER);
        }

        private void animateFocus(boolean in) {
            focusTimer.stop();
focusTimer.addActionListener(e -> {
                focusProgress += in ? 0.12f : -0.12f;
                focusProgress = Math.max(0f, Math.min(1f, focusProgress));
                repaint();
                if ((in && focusProgress>=1f)||(!in && focusProgress<=0f)) focusTimer.stop();
            });
            focusTimer.start();
        }

        void flashError() {
            errorState = true;
            repaint();
            Point origin = getLocation();
            int[] offsets = {-6,6,-4,4,-2,2,0};
            final int[] idx = {0};
            Timer shake = new Timer(40, null);
            shake.addActionListener(e -> {
                if (idx[0]<offsets.length) setLocation(origin.x+offsets[idx[0]++], origin.y);
                else { setLocation(origin); shake.stop(); }
            });
            shake.start();
        }

        String getText() {
            String t = field.getText();
            return t.equals(placeholder) ? "" : t;
        }

        JTextField getTextField() { return field; }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2=(Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(BG_FIELD);
            g2.fillRoundRect(0,0,getWidth(),getHeight(),10,10);
            Color bc;
            if (errorState) {
                bc = ACCENT_RED;
            } else {
                int r=(int)(BORDER_DIM.getRed()  +(BORDER_FOCUS.getRed()  -BORDER_DIM.getRed()  )*focusProgress);
                int gr=(int)(BORDER_DIM.getGreen()+(BORDER_FOCUS.getGreen()-BORDER_DIM.getGreen())*focusProgress);
                int b=(int)(BORDER_DIM.getBlue() +(BORDER_FOCUS.getBlue() -BORDER_DIM.getBlue() )*focusProgress);
                bc = new Color(r,gr,b);
            }
            g2.setColor(bc);
            g2.setStroke(new BasicStroke(1.4f));
            g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,10,10);
            if (focusProgress>0.1f && !errorState) {
                int gA=(int)(30*focusProgress);
                g2.setColor(new Color(ACCENT_BLUE.getRed(),ACCENT_BLUE.getGreen(),ACCENT_BLUE.getBlue(),gA));
                g2.setStroke(new BasicStroke(3.0f));
                g2.drawRoundRect(-1,-1,getWidth()+1,getHeight()+1,12,12);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // selectable chronotype marketing card with hover interpolation and separate selection animation state
    private static class ChronoTypeCard extends JPanel {
        private boolean selected;
        private float hoverP=0f, selectP;
        private final Color accent;
        private final Timer hoverT, selectT;

        ChronoTypeCard(String emoji, String name, String desc, String energy, Color accent, boolean sel) {
            this.accent=accent; this.selected=sel; this.selectP=sel?1f:0f;
            setOpaque(false);
            setLayout(new BorderLayout());
            setBorder(new EmptyBorder(14,14,14,14));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            hoverT=new Timer(16,null); selectT=new Timer(16,null);

            JPanel inner=new JPanel();
            inner.setOpaque(false);
            inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));

            JLabel el=new JLabel(emoji); el.setFont(new Font("Segoe UI Emoji",Font.PLAIN,22)); el.setAlignmentX(LEFT_ALIGNMENT);
            JLabel nl=new JLabel(name);  nl.setFont(new Font("Segoe UI",Font.BOLD,13)); nl.setForeground(TEXT_PRIMARY); nl.setAlignmentX(LEFT_ALIGNMENT); nl.setBorder(new EmptyBorder(6,0,2,0));
            JLabel dl=new JLabel(desc);  dl.setFont(new Font("Segoe UI",Font.PLAIN,11)); dl.setForeground(TEXT_DIM); dl.setAlignmentX(LEFT_ALIGNMENT);
            JLabel enl=new JLabel(energy); enl.setFont(new Font("Segoe UI",Font.BOLD,11)); enl.setForeground(accent); enl.setAlignmentX(LEFT_ALIGNMENT); enl.setBorder(new EmptyBorder(4,0,0,0));

            inner.add(el); inner.add(nl); inner.add(dl); inner.add(enl);
            add(inner, BorderLayout.CENTER);

            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { animH(true); }
                @Override public void mouseExited(MouseEvent e)  { animH(false); }
            });
        }

        private void animH(boolean in) {
            hoverT.stop();
hoverT.addActionListener(e -> {
                hoverP+=in?0.12f:-0.12f; hoverP=Math.max(0f,Math.min(1f,hoverP)); repaint();
                if((in&&hoverP>=1f)||(!in&&hoverP<=0f)) hoverT.stop();
            });
            hoverT.start();
        }

        void setSelected(boolean sel) {
            this.selected=sel; float target=sel?1f:0f;
            selectT.stop();
selectT.addActionListener(e -> {
                selectP+=sel?0.12f:-0.12f; selectP=Math.max(0f,Math.min(1f,selectP)); repaint();
                if(Math.abs(selectP-target)<0.01f) selectT.stop();
            });
            selectT.start();
        }

        boolean isSelected() { return selected; }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2=(Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int bR=(int)(BG_FIELD.getRed()  +(accent.getRed()  -BG_FIELD.getRed()  )*selectP*0.12f);
            int bG=(int)(BG_FIELD.getGreen()+(accent.getGreen()-BG_FIELD.getGreen())*selectP*0.12f);
            int bB=(int)(BG_FIELD.getBlue() +(accent.getBlue() -BG_FIELD.getBlue() )*selectP*0.12f);
            g2.setColor(new Color(Math.min(255,bR+(int)(8*hoverP)),Math.min(255,bG+(int)(5*hoverP)),Math.min(255,bB+(int)(12*hoverP))));
            g2.fillRoundRect(0,0,getWidth(),getHeight(),12,12);
            float prog=Math.max(hoverP,selectP);
            int bA=(int)(50+180*prog);
            g2.setColor(new Color(accent.getRed(),accent.getGreen(),accent.getBlue(),bA));
            g2.setStroke(new BasicStroke(selected?1.8f:1.0f));
            g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,12,12);
            if(selectP>0.1f) {
                g2.setColor(new Color(accent.getRed(),accent.getGreen(),accent.getBlue(),(int)(25*selectP)));
                g2.setStroke(new BasicStroke(4f));
                g2.drawRoundRect(-2,-2,getWidth()+3,getHeight()+3,14,14);
                GradientPaint gp=new GradientPaint(0,0,new Color(accent.getRed(),accent.getGreen(),accent.getBlue(),0),getWidth()/2f,0,new Color(accent.getRed(),accent.getGreen(),accent.getBlue(),(int)(200*selectP)),true);
                g2.setPaint(gp);
                g2.fillRoundRect(0,0,getWidth(),3,3,3);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // custom painted launch control that fires action listeners from mouse release hit test instead of stock jbutton chrome
    private static class GlowButton extends JPanel {
        private final String text;
        private final Color  accent;
        private float hP=0f, pP=0f;
        private final Timer hT;
        private final List<ActionListener> listeners=new ArrayList<>();

        GlowButton(String text, Color accent) {
            this.text=text; this.accent=accent;
            setOpaque(false);
            setPreferredSize(new Dimension(0,52));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            hT=new Timer(16,null);
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { animH(true); }
                @Override public void mouseExited(MouseEvent e)  { animH(false); }
                @Override public void mousePressed(MouseEvent e) { pP=1f; repaint(); }
                @Override public void mouseReleased(MouseEvent e) {
                    pP=0f; repaint();
                    if(contains(e.getPoint())) {
                        ActionEvent ae=new ActionEvent(this,ActionEvent.ACTION_PERFORMED,"click");
                        listeners.forEach(l->l.actionPerformed(ae));
                    }
                }
            });
        }

        void addActionListener(ActionListener l) { listeners.add(l); }

        private void animH(boolean in) {
            hT.stop();
hT.addActionListener(e -> {
                hP+=in?0.10f:-0.10f; hP=Math.max(0f,Math.min(1f,hP)); repaint();
                if((in&&hP>=1f)||(!in&&hP<=0f)) hT.stop();
            });
            hT.start();
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2=(Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            float scale=1f-pP*0.02f;
            int w=(int)(getWidth()*scale), h=(int)(getHeight()*scale);
            int ox=(getWidth()-w)/2, oy=(getHeight()-h)/2;
            if(hP>0.05f) {
                g2.setColor(new Color(accent.getRed(),accent.getGreen(),accent.getBlue(),(int)(35*hP)));
                g2.fillRoundRect(ox-4,oy-4,w+8,h+8,18,18);
            }
            int base=(int)(50+70*hP);
            g2.setColor(new Color(accent.getRed(),accent.getGreen(),accent.getBlue(),base));
            g2.fillRoundRect(ox,oy,w,h,12,12);
            g2.setColor(new Color(accent.getRed(),accent.getGreen(),accent.getBlue(),200));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(ox,oy,w-1,h-1,12,12);
            g2.setFont(new Font("Segoe UI",Font.BOLD,14));
            g2.setColor(TEXT_PRIMARY);
            FontMetrics fm=g2.getFontMetrics();
            g2.drawString(text, ox+(w-fm.stringWidth(text))/2, oy+(h-fm.getHeight())/2+fm.getAscent());
            g2.dispose();
        }
    }
}
