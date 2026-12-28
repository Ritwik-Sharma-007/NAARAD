const express = require('express');
const router = express.Router();
const { client } = require('./apiClient');

router.get('/announce-page/:beneficiaryId', (req, res) => {
  res.render('announce', {
    beneficiaryId: req.params.beneficiaryId,
    targetLang: req.query.targetLang || 'hi',
  });
});

router.post('/announce/:beneficiaryId', async (req, res) => {
  const api = client(req.session.token);
  const { targetLang } = req.body;
  const resp = await api.post(
    `/api/scheme/check-and-announce/${req.params.beneficiaryId}?targetLang=${encodeURIComponent(targetLang)}`,
    req.body.contextFields || {}
  );
  res.json(resp.data);
});

module.exports = router;
