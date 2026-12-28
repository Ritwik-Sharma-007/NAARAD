const express = require('express');
const router = express.Router();
const { client } = require('./apiClient');

const DEPARTMENTS = [
  { code: 'ASHA', label: 'ASHA Worker' },
  { code: 'AANGANWADI', label: 'Aanganwadi Worker' },
  { code: 'ADO', label: 'Agriculture Dev. Officer' },
  { code: 'ANM', label: 'ANM' },
  { code: 'SURVEYOR', label: 'Surveyor' },
  { code: 'PHC', label: 'PHC Staff' },
];

router.get('/login', (req, res) => {
  res.render('login', { departments: DEPARTMENTS, error: null });
});

router.post('/login', async (req, res) => {
  const { uid, password, departmentCode } = req.body;
  try {
    const resp = await client().post('/api/auth/login', { uid, password, departmentCode });
    if (resp.status !== 200) {
      return res.render('login', { departments: DEPARTMENTS, error: resp.data.error || 'Login failed' });
    }
    req.session.token = resp.data.token;
    req.session.fullName = resp.data.fullName;
    req.session.departmentCode = resp.data.departmentCode;
    req.session.jurisdictionId = resp.data.jurisdictionId;
    res.redirect('/dashboard');
  } catch (err) {
    res.render('login', { departments: DEPARTMENTS, error: 'Could not reach backend. Check local server is running.' });
  }
});

router.get('/logout', (req, res) => {
  req.session.destroy(() => res.redirect('/login'));
});

module.exports = router;
