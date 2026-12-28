const express = require('express');
const router = express.Router();
const { client } = require('./apiClient');

router.get('/lookup', (req, res) => {
  res.render('lookup', { result: null, error: null, notFound: false });
});

router.post('/lookup', async (req, res) => {
  const { govtIdType, govtIdNumber } = req.body;
  const api = client(req.session.token, req.session.jurisdictionId);

  const resp = await api.post('/api/beneficiary/lookup', { govtIdType, govtIdNumber });

  if (resp.status === 200) {
    return res.render('lookup', { result: resp.data, error: null, notFound: false });
  }
  if (resp.status === 404) {
    return res.render('lookup', { result: null, error: null, notFound: true });
  }
  res.render('lookup', { result: null, error: 'Lookup failed. Try again.', notFound: false });
});

router.post('/register-offline', async (req, res) => {
  const api = client(req.session.token, req.session.jurisdictionId);
  const resp = await api.post('/api/beneficiary/register-offline', req.body);
  res.render('lookup', { result: resp.status === 200 ? resp.data : null,
                          error: resp.status !== 200 ? 'Registration failed' : null, notFound: false });
});

module.exports = router;
