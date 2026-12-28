require('dotenv').config();
const express = require('express');
const session = require('express-session');
const path = require('path');

const authRoutes = require('./routes/auth');
const dashboardRoutes = require('./routes/dashboard');
const beneficiaryRoutes = require('./routes/beneficiary');
const serviceRoutes = require('./routes/service');
const schemeRoutes = require('./routes/scheme');

const app = express();

app.set('view engine', 'ejs');
app.set('views', path.join(__dirname, 'views'));
app.use(express.json({ limit: '25mb' })); 
app.use(express.urlencoded({ extended: true, limit: '25mb' }));
app.use(express.static(path.join(__dirname, 'public')));

app.use(session({
  secret: process.env.SESSION_SECRET || 'change-this-session-secret',
  resave: false,
  saveUninitialized: false,
  cookie: { maxAge: 8 * 60 * 60 * 1000 } // 8h shift
}));

// Auth guard for everything except /login
function requireAuth(req, res, next) {
  if (!req.session.token) return res.redirect('/login');
  next();
}

app.use('/', authRoutes);
app.use('/dashboard', requireAuth, dashboardRoutes);
app.use('/beneficiary', requireAuth, beneficiaryRoutes);
app.use('/service', requireAuth, serviceRoutes);
app.use('/scheme', requireAuth, schemeRoutes);

app.get('/', (req, res) => res.redirect(req.session.token ? '/dashboard' : '/login'));

const PORT = process.env.PORT || 3000;
app.listen(PORT, () => console.log(`FieldAssist frontend running on http://localhost:${PORT}`));
